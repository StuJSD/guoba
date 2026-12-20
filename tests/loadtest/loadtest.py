#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""guoba 阶梯并发压测工具（Python 3 标准库，零外部依赖）。

设计要点
- 闭环负载模型：每个并发 worker 在测量窗口内循环执行「场景链」，不预先堆积请求。
- 连接复用：每个 worker 独占一条 stdlib http.client keep-alive 连接；避免 urllib 每次新建 socket 导致 Windows 临时端口耗尽（WinError 10048）污染结果。
- 配置驱动：scenarios.json 定义 base-url、场景与断言、并发阶梯、时长、超时、输出目录。
- 只读 GET：本工具不构造或写入任何业务数据；换环境只改配置或命令行参数。
- 指标：吞吐量、错误率、响应时间 min/avg/P50/P90/P95/P99/max（最近秩法）。
- 日志关联：每请求注入唯一 W3C traceparent（默认开启），请求级 trace_id 记为注入的 trace-id，
  可与网关/商品服务 ECS 日志的 `trace.id` 精确关联；慢请求（elapsed > 阈值，默认 100ms）全量保留到 slow_samples。
- 断言失败与单请求异常均记录但不中断整档；存在失败或超过已配置错误率阈值时退出码非 0。
- 阈值未配置（null）时记录实测值并标注「待架构师与测试工程师共同确认」，不宣称达标。

退出码
  0 = 执行完成，全部请求断言通过，且未超过已配置阈值（阈值未建立时仍为「待确认」）
  1 = 存在请求失败，或错误率超过已配置阈值
  2 = 配置错误 / 环境不可达 / 运行期异常

用法
  python3 tests/loadtest/loadtest.py
  python3 tests/loadtest/loadtest.py --concurrency 2 --duration 3 --warmup 4
  python3 tests/loadtest/loadtest.py --base-url http://192.168.1.6:30080 --scenarios health,hello
  python3 tests/loadtest/loadtest.py --duration 60 --slow-sample-threshold-ms 100
  python3 tests/loadtest/loadtest.py --no-trace-inject --slow-sample-threshold-ms 0  # 旧行为
"""

from __future__ import annotations

import argparse
import html
import http.client
import json
import math
import platform
import secrets
import statistics
import subprocess
import sys
import time
from array import array
from concurrent.futures import ThreadPoolExecutor, wait
from datetime import datetime
from pathlib import Path
from typing import Any
from urllib.parse import urlsplit

REPO_ROOT = Path(__file__).resolve().parents[2]
MISSING = object()
USER_AGENT = "guoba-loadtest/1.0 (stdlib-only)"


# --------------------------------------------------------------------------- #
# 通用工具
# --------------------------------------------------------------------------- #
def now_stamp() -> str:
    return datetime.now().strftime("%Y%m%d-%H%M%S")


def iso_now() -> str:
    return datetime.now().astimezone().isoformat(timespec="seconds")


def workspace_git_head() -> str | None:
    """取工作区 git HEAD，仅作复现参考；不代表已部署镜像的 SHA。"""
    try:
        out = subprocess.run(
            ["git", "rev-parse", "HEAD"],
            cwd=str(REPO_ROOT),
            capture_output=True,
            text=True,
            timeout=5,
            check=False,
        )
        if out.returncode == 0:
            return out.stdout.strip() or None
    except Exception:
        pass
    return None


def new_traceparent() -> tuple[str, str]:
    """生成每请求唯一的 W3C traceparent：00-<32hex trace-id>-<16hex span-id>-01。

    trace-id 用 secrets.token_hex(16)（32 位小写 hex），span-id 用 secrets.token_hex(8)。
    每次调用都重新生成，绝不复用，便于按 trace.id 在 ES 精确关联网关/商品日志。
    """
    trace_id = secrets.token_hex(16)
    span_id = secrets.token_hex(8)
    return trace_id, f"00-{trace_id}-{span_id}-01"


def dotted_get(obj: Any, dotted: str) -> Any:
    cur = obj
    for part in dotted.split("."):
        if isinstance(cur, dict) and part in cur:
            cur = cur[part]
        else:
            return MISSING
    return cur


def percentile(sorted_values: array, pct: float) -> float | None:
    """最近秩法（nearest-rank）：rank = ceil(p/100 * n)，取 sorted[rank-1]。"""
    n = len(sorted_values)
    if n == 0:
        return None
    if n == 1:
        return float(sorted_values[0])
    rank = max(1, min(n, math.ceil(pct / 100.0 * n)))
    return float(sorted_values[rank - 1])


def latency_block(latencies: array) -> dict[str, float | int | None]:
    if not latencies:
        return {
            "count": 0,
            "min_ms": None,
            "avg_ms": None,
            "p50_ms": None,
            "p90_ms": None,
            "p95_ms": None,
            "p99_ms": None,
            "max_ms": None,
        }
    ordered = sorted(latencies)
    return {
        "count": len(ordered),
        "min_ms": round(float(ordered[0]), 3),
        "avg_ms": round(statistics.fmean(ordered), 3),
        "p50_ms": round(percentile(ordered, 50), 3),
        "p90_ms": round(percentile(ordered, 90), 3),
        "p95_ms": round(percentile(ordered, 95), 3),
        "p99_ms": round(percentile(ordered, 99), 3),
        "max_ms": round(float(ordered[-1]), 3),
    }


def metrics_block(
    latencies: array,
    success: int,
    failed: int,
    elapsed_seconds: float,
) -> dict[str, Any]:
    total = success + failed
    block: dict[str, Any] = {
        "total_requests": total,
        "success": success,
        "failed": failed,
        "error_rate": round(failed / total, 6) if total else 0.0,
        "elapsed_seconds": round(elapsed_seconds, 3),
        "throughput_rps": round(total / elapsed_seconds, 3) if elapsed_seconds > 0 else 0.0,
    }
    block["latency_ms"] = latency_block(latencies)
    return block


# --------------------------------------------------------------------------- #
# 断言与单请求执行
# --------------------------------------------------------------------------- #
def check_assertions(status: int | None, body: Any, spec: dict[str, Any]) -> list[str]:
    """按配置声明式断言；返回失败原因列表，空列表表示通过。"""
    reasons: list[str] = []

    expected_status = spec.get("http_status")
    if expected_status is not None and status != expected_status:
        reasons.append(f"http_status={status}，期望 {expected_status}")

    for field, expected in (spec.get("json_equals") or {}).items():
        actual = dotted_get(body, field)
        if actual is MISSING or actual != expected:
            reasons.append(f"json {field}={actual!r}，期望 {expected!r}")

    for field in spec.get("json_nonempty") or []:
        actual = dotted_get(body, field)
        if actual is MISSING or actual in (None, "", [], {}):
            reasons.append(f"json {field} 缺失或为空")

    for field in spec.get("json_present") or []:
        if dotted_get(body, field) is MISSING:
            reasons.append(f"json {field} 缺失")

    return reasons


def new_connection(target: dict[str, Any], timeout: float) -> http.client.HTTPConnection:
    """按目标新建一个连接；由 worker 复用，避免每次请求新建 socket 耗尽临时端口。"""
    if target["scheme"] == "https":
        return http.client.HTTPSConnection(target["host"], target["port"], timeout=timeout)
    return http.client.HTTPConnection(target["host"], target["port"], timeout=timeout)


def do_request(
    holder: dict[str, Any],
    target: dict[str, Any],
    scenario: dict[str, Any],
    timeout: float,
    trace_inject: bool = False,
) -> dict[str, Any]:
    """执行一次 GET（连接复用），返回请求级记录；不抛异常，异常转成失败原因。

    trace_inject=True 时每请求注入唯一 W3C traceparent，并把注入的 trace-id 记为 trace_id，
    便于按 trace.id 精确关联 ES 中的网关/商品日志；默认 False 保持旧行为（仅从响应取 traceId）。
    """
    path = scenario["path"]
    url = target["base_url"] + path
    started = time.perf_counter()
    status: int | None = None
    body: Any = None
    trace_id: str | None = None
    err_type: str | None = None
    err_msg: str | None = None

    injected_trace_id: str | None = None
    traceparent: str | None = None
    headers = {"User-Agent": USER_AGENT, "Accept": "application/json"}
    if trace_inject:
        injected_trace_id, traceparent = new_traceparent()
        headers["traceparent"] = traceparent

    conn = holder.get("conn")
    if conn is None:
        try:
            conn = new_connection(target, timeout)
            holder["conn"] = conn
        except Exception as exc:
            err_type = type(exc).__name__
            err_msg = str(exc)

    if conn is not None and err_type is None:
        try:
            conn.request(
                str(scenario.get("method", "GET")).upper(),
                path,
                headers=headers,
            )
            response = conn.getresponse()
            status = int(response.status)
            header_trace = response.getheader("X-Trace-Id")
            if header_trace:
                trace_id = header_trace
            raw = response.read()
            try:
                body = json.loads(raw.decode("utf-8", "replace"))
            except Exception:
                body = None
            if (response.getheader("Connection") or "").strip().lower() == "close":
                holder["conn"] = None
                conn.close()
        except Exception as exc:
            err_type = type(exc).__name__
            err_msg = str(exc)
            holder["conn"] = None
            try:
                conn.close()
            except Exception:
                pass

    elapsed_ms = (time.perf_counter() - started) * 1000.0

    reasons: list[str] = []
    if err_type:
        reasons.append(f"{err_type}: {err_msg}")
    if body is None and err_type is None:
        reasons.append("响应体不是合法 JSON")
    reasons.extend(check_assertions(status, body, scenario.get("assertions") or {}))

    if isinstance(body, dict) and not trace_id:
        trace_id = body.get("traceId") or None

    # trace_id 记为本次注入的 trace-id（与响应体/日志对齐）；未注入时保持旧行为取响应值。
    record_trace_id = injected_trace_id or trace_id
    return {
        "ts": datetime.now().astimezone().isoformat(timespec="milliseconds"),
        "scenario": scenario["name"],
        "url": url,
        "status": status,
        "elapsed_ms": round(elapsed_ms, 3),
        "success": not reasons,
        "reasons": reasons,
        "trace_id": record_trace_id,
        "traceparent": traceparent,
        "response_trace_id": trace_id,
        "trace_id_match": (
            (injected_trace_id == trace_id) if (injected_trace_id and trace_id) else None
        ),
        "err_type": err_type,
    }


def parse_target(base_url: str) -> dict[str, Any]:
    parts = urlsplit(base_url.rstrip("/"))
    scheme = parts.scheme.lower()
    if scheme not in ("http", "https"):
        raise SystemExit(f"[配置错误] base_url 须以 http:// 或 https:// 开头：{base_url}")
    host = parts.hostname
    if not host:
        raise SystemExit(f"[配置错误] base_url 缺少主机名：{base_url}")
    port = parts.port or (443 if scheme == "https" else 80)
    return {"base_url": base_url.rstrip("/"), "scheme": scheme, "host": host, "port": port}


# --------------------------------------------------------------------------- #
# 压测执行
# --------------------------------------------------------------------------- #
def run_warmup(
    target: dict[str, Any],
    scenarios: list[dict[str, Any]],
    count: int,
    timeout: float,
    trace_inject: bool = False,
) -> dict[str, Any]:
    success = 0
    failed = 0
    reasons: dict[str, int] = {}
    holder: dict[str, Any] = {"conn": None}
    for i in range(count):
        scenario = scenarios[i % len(scenarios)]
        record = do_request(holder, target, scenario, timeout, trace_inject)
        if record["success"]:
            success += 1
        else:
            failed += 1
            key = record["reasons"][0] if record["reasons"] else "unknown"
            reasons[key] = reasons.get(key, 0) + 1
    if holder.get("conn") is not None:
        try:
            holder["conn"].close()
        except Exception:
            pass
    return {"requests": count, "success": success, "failed": failed, "failure_reasons": reasons}


def worker(
    deadline: float,
    target: dict[str, Any],
    scenarios: list[dict[str, Any]],
    timeout: float,
    sample_limit: int,
    slow_threshold_ms: float = 0.0,
    trace_inject: bool = False,
) -> dict[str, Any]:
    """单个虚拟用户：在测量窗口内循环执行场景链，直到 deadline。

    slow_threshold_ms > 0 时，elapsed_ms 超过阈值的请求全量写入 slow_samples，不受 sample_limit 限制。
    """
    holder: dict[str, Any] = {"conn": None}
    all_latencies: array = array("d")
    per_scenario: dict[str, dict[str, Any]] = {
        sc["name"]: {"latencies": array("d"), "success": 0, "failed": 0}
        for sc in scenarios
    }
    success = 0
    failed = 0
    reason_counts: dict[str, int] = {}
    success_samples: list[dict[str, Any]] = []
    failure_samples: list[dict[str, Any]] = []
    slow_samples: list[dict[str, Any]] = []
    slow_count = 0

    while time.monotonic() < deadline:
        for scenario in scenarios:
            record = do_request(holder, target, scenario, timeout, trace_inject)
            name = scenario["name"]
            all_latencies.append(record["elapsed_ms"])
            per_scenario[name]["latencies"].append(record["elapsed_ms"])

            if slow_threshold_ms > 0 and record["elapsed_ms"] > slow_threshold_ms:
                slow_count += 1
                slow_samples.append(record)

            if record["success"]:
                success += 1
                per_scenario[name]["success"] += 1
                if len(success_samples) < sample_limit:
                    success_samples.append(record)
            else:
                failed += 1
                per_scenario[name]["failed"] += 1
                key = record["reasons"][0] if record["reasons"] else "unknown"
                reason_counts[key] = reason_counts.get(key, 0) + 1
                if len(failure_samples) < sample_limit:
                    failure_samples.append(record)

    if holder.get("conn") is not None:
        try:
            holder["conn"].close()
        except Exception:
            pass

    return {
        "latencies": all_latencies,
        "per_scenario": per_scenario,
        "success": success,
        "failed": failed,
        "reason_counts": reason_counts,
        "success_samples": success_samples,
        "failure_samples": failure_samples,
        "slow_samples": slow_samples,
        "slow_count": slow_count,
    }


def merge_worker_results(results: list[dict[str, Any]]) -> dict[str, Any]:
    latencies: array = array("d")
    per_scenario: dict[str, dict[str, Any]] = {}
    success = 0
    failed = 0
    reason_counts: dict[str, int] = {}
    success_samples: list[dict[str, Any]] = []
    failure_samples: list[dict[str, Any]] = []
    slow_samples: list[dict[str, Any]] = []
    slow_count = 0

    for result in results:
        latencies.extend(result["latencies"])
        success += result["success"]
        failed += result["failed"]
        slow_count += result.get("slow_count", 0)
        for key, value in result["reason_counts"].items():
            reason_counts[key] = reason_counts.get(key, 0) + value
        for name, item in result["per_scenario"].items():
            slot = per_scenario.setdefault(
                name, {"latencies": array("d"), "success": 0, "failed": 0}
            )
            slot["latencies"].extend(item["latencies"])
            slot["success"] += item["success"]
            slot["failed"] += item["failed"]
        success_samples.extend(result["success_samples"])
        failure_samples.extend(result["failure_samples"])
        slow_samples.extend(result.get("slow_samples", []))

    return {
        "latencies": latencies,
        "per_scenario": per_scenario,
        "success": success,
        "failed": failed,
        "reason_counts": reason_counts,
        "success_samples": success_samples,
        "failure_samples": failure_samples,
        "slow_samples": slow_samples,
        "slow_count": slow_count,
    }


def run_stage(
    stage_index: int,
    stage: dict[str, Any],
    target: dict[str, Any],
    scenarios: list[dict[str, Any]],
    timeout: float,
    warmup_count: int,
    sample_limit: int,
    slow_threshold_ms: float = 0.0,
    trace_inject: bool = False,
) -> tuple[dict[str, Any], dict[str, Any]]:
    concurrency = int(stage["concurrency"])
    duration = float(stage["duration_seconds"])

    warmup = run_warmup(target, scenarios, warmup_count, timeout, trace_inject) if warmup_count else {
        "requests": 0, "success": 0, "failed": 0, "failure_reasons": {}
    }

    started = time.monotonic()
    deadline = started + duration
    results: list[dict[str, Any]] = []
    with ThreadPoolExecutor(max_workers=concurrency, thread_name_prefix="lt") as executor:
        futures = [
            executor.submit(
                worker, deadline, target, scenarios, timeout, sample_limit,
                slow_threshold_ms, trace_inject,
            )
            for _ in range(concurrency)
        ]
        # 每个 worker 最多比 deadline 多耗一次请求超时，留缓冲后收敛。
        done, not_done = wait(futures, timeout=duration + timeout + 10.0)
        for future in done:
            try:
                results.append(future.result())
            except Exception as exc:
                results.append(
                    {
                        "latencies": array("d"),
                        "per_scenario": {},
                        "success": 0,
                        "failed": 1,
                        "reason_counts": {f"WorkerError: {type(exc).__name__}": 1},
                        "success_samples": [],
                        "failure_samples": [],
                        "slow_samples": [],
                        "slow_count": 0,
                    }
                )
        for future in not_done:
            future.cancel()
    elapsed = time.monotonic() - started

    merged = merge_worker_results(results)
    summary = {
        "stage_index": stage_index,
        "concurrency": concurrency,
        "configured_duration_seconds": duration,
        "warmup": warmup,
        "overall": metrics_block(merged["latencies"], merged["success"], merged["failed"], elapsed),
        "scenarios": {},
        "failure_reason_counts": merged["reason_counts"],
        "slow_request_count": merged["slow_count"],
    }
    for name, item in merged["per_scenario"].items():
        summary["scenarios"][name] = metrics_block(
            item["latencies"], item["success"], item["failed"], elapsed
        )
    summary["unfinished_workers"] = len(not_done)

    raw = {
        "stage_index": stage_index,
        "concurrency": concurrency,
        "scenario_order": [sc["name"] for sc in scenarios],
        "sample_limit_per_kind_per_stage": sample_limit,
        "slow_sample_threshold_ms": slow_threshold_ms,
        "note": (
            "请求级明细为采样：成功/失败各最多保留 sample_limit 条；统计指标基于全部请求。"
            "slow_samples 为慢请求全量保留，不受 sample_limit 限制（threshold<=0 时关闭）。"
        ),
        "total_requests": merged["success"] + merged["failed"],
        "slow_request_count": merged["slow_count"],
        "failure_reason_counts": merged["reason_counts"],
        "success_samples": merged["success_samples"][:sample_limit],
        "failure_samples": merged["failure_samples"][:sample_limit],
        "slow_samples": merged["slow_samples"],
    }
    return summary, raw


# --------------------------------------------------------------------------- #
# 报告产物
# --------------------------------------------------------------------------- #
def build_html(summary: dict[str, Any], raw: dict[str, Any] | None = None) -> str:
    env = summary["environment"]
    overall = summary["overall"]
    stages = summary["stages"]
    threshold = summary["thresholds"]
    esc = html.escape

    def e(value: Any) -> str:
        return esc(str(value if value is not None else "—"))

    max_rps = max([s["overall"]["throughput_rps"] for s in stages] or [0]) or 1.0

    rows = []
    for stage in stages:
        o = stage["overall"]
        lat = o["latency_ms"]
        rows.append(
            "<tr>"
            f"<td>{e(stage['concurrency'])}</td>"
            f"<td>{e(o['total_requests'])}</td>"
            f"<td>{e(o['success'])}</td>"
            f"<td>{e(o['failed'])}</td>"
            f"<td>{e(o['error_rate'])}</td>"
            f"<td>{e(o['throughput_rps'])}</td>"
            f"<td>{e(lat['min_ms'])}</td>"
            f"<td>{e(lat['avg_ms'])}</td>"
            f"<td>{e(lat['p50_ms'])}</td>"
            f"<td>{e(lat['p90_ms'])}</td>"
            f"<td>{e(lat['p95_ms'])}</td>"
            f"<td>{e(lat['p99_ms'])}</td>"
            f"<td>{e(lat['max_ms'])}</td>"
            "</tr>"
        )

    bars = []
    for stage in stages:
        rps = stage["overall"]["throughput_rps"]
        width = 100.0 * rps / max_rps
        bars.append(
            "<div class='bar-row'>"
            f"<span class='bar-label'>并发 {e(stage['concurrency'])}</span>"
            "<span class='bar-track'>"
            f"<span class='bar-fill' style='width:{width:.1f}%'></span>"
            "</span>"
            f"<span class='bar-value'>{e(rps)} req/s</span>"
            "</div>"
        )

    scenario_sections = []
    for stage in stages:
        lines = []
        for name, metrics in stage["scenarios"].items():
            lat = metrics["latency_ms"]
            lines.append(
                "<tr>"
                f"<td>{e(name)}</td>"
                f"<td>{e(metrics['total_requests'])}</td>"
                f"<td>{e(metrics['failed'])}</td>"
                f"<td>{e(metrics['error_rate'])}</td>"
                f"<td>{e(metrics['throughput_rps'])}</td>"
                f"<td>{e(lat['p50_ms'])}</td>"
                f"<td>{e(lat['p95_ms'])}</td>"
                f"<td>{e(lat['p99_ms'])}</td>"
                "</tr>"
            )
        scenario_sections.append(
            "<details>"
            f"<summary>并发 {e(stage['concurrency'])} — 分场景指标</summary>"
            "<table><thead><tr><th>场景</th><th>请求数</th><th>失败</th><th>错误率</th>"
            "<th>吞吐 req/s</th><th>P50 ms</th><th>P95 ms</th><th>P99 ms</th></tr></thead>"
            f"<tbody>{''.join(lines)}</tbody></table></details>"
        )

    failure_details = []
    for stage in stages:
        reasons = stage.get("failure_reason_counts", {})
        if reasons:
            items = "".join(f"<li>{e(k)} × {e(v)}</li>" for k, v in reasons.items())
            failure_details.append(
                f"<details><summary>并发 {e(stage['concurrency'])} — 失败原因</summary><ul>{items}</ul></details>"
            )
    if not failure_details:
        failure_details.append("<p class='ok'>本次执行未记录到失败请求。</p>")

    slow_details: list[str] = []
    if raw:
        for raw_stage in raw.get("stages", []):
            slow = raw_stage.get("slow_samples") or []
            if not slow:
                continue
            slow_threshold = raw_stage.get("slow_sample_threshold_ms")
            lines = "".join(
                "<tr>"
                f"<td>{e(rec.get('scenario'))}</td>"
                f"<td>{e(rec.get('elapsed_ms'))}</td>"
                f"<td>{e(rec.get('trace_id'))}</td>"
                f"<td>{e(rec.get('status'))}</td>"
                f"<td>{e(rec.get('trace_id_match'))}</td>"
                "</tr>"
                for rec in slow[:100]
            )
            more = f"（下表仅列前 100 / 共 {e(len(slow))} 条）" if len(slow) > 100 else ""
            slow_details.append(
                "<details>"
                f"<summary>并发 {e(raw_stage.get('concurrency'))} — 慢请求样本 "
                f"(elapsed &gt; {e(slow_threshold)}ms，全量 {e(len(slow))} 条){more}</summary>"
                "<table><thead><tr><th>场景</th><th>elapsed ms</th><th>trace_id</th>"
                "<th>status</th><th>trace_id_match</th></tr></thead>"
                f"<tbody>{lines}</tbody></table></details>"
            )
    if not slow_details:
        slow_details.append("<p class='note'>本次未记录到超过阈值的慢请求，或慢请求必留未启用。</p>")

    gate_note = (
        "阈值未建立：按 `05-01` §2.3 记录实测值，需架构师与测试工程师共同确认，本工具不宣称达标。"
        if threshold["error_rate"] is None
        else f"已配置错误率阈值 {threshold['error_rate']}（命令行或配置注入）。"
    )

    return f"""<!DOCTYPE html>
<html lang="zh-CN">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<title>guoba 压测报告 {e(summary['run_id'])}</title>
<style>
:root {{ --ink:#1f2937; --muted:#6b7280; --line:#e5e7eb; --bg:#f8fafc; --card:#fff; --accent:#2563eb; --warn:#b45309; --bad:#b91c1c; --good:#15803d; }}
* {{ box-sizing:border-box; }}
body {{ margin:0; padding:24px; background:var(--bg); color:var(--ink); font-family:-apple-system,BlinkMacSystemFont,"Segoe UI","PingFang SC","Microsoft YaHei",sans-serif; line-height:1.6; }}
.wrap {{ max-width:1280px; margin:0 auto; }}
h1 {{ font-size:24px; margin:0 0 4px; }}
h2 {{ font-size:18px; margin:28px 0 10px; }}
.sub {{ color:var(--muted); font-size:13px; margin-bottom:18px; }}
.card {{ background:var(--card); border:1px solid var(--line); border-radius:10px; padding:18px; margin-bottom:18px; }}
.banner {{ border-left:5px solid var(--accent); }}
.kv {{ display:grid; grid-template-columns:repeat(auto-fit,minmax(240px,1fr)); gap:8px 20px; font-size:14px; }}
.kv b {{ color:var(--muted); font-weight:600; }}
.badge {{ display:inline-block; padding:2px 10px; border-radius:999px; font-size:13px; font-weight:600; }}
.badge-wait {{ background:#fef3c7; color:var(--warn); }}
.badge-fail {{ background:#fee2e2; color:var(--bad); }}
.badge-ok {{ background:#dcfce7; color:var(--good); }}
table {{ width:100%; border-collapse:collapse; font-size:13px; }}
th,td {{ border-bottom:1px solid var(--line); padding:8px 10px; text-align:right; white-space:nowrap; }}
th:first-child,td:first-child {{ text-align:left; }}
th {{ background:#f1f5f9; font-weight:600; }}
.scroll {{ overflow-x:auto; }}
.bar-row {{ display:flex; align-items:center; gap:10px; margin:8px 0; font-size:13px; }}
.bar-label {{ width:64px; color:var(--muted); }}
.bar-track {{ flex:1; height:14px; background:#eef2f7; border-radius:7px; overflow:hidden; }}
.bar-fill {{ display:block; height:100%; background:var(--accent); }}
.bar-value {{ width:110px; text-align:right; }}
details {{ margin:8px 0; border:1px solid var(--line); border-radius:8px; padding:8px 12px; background:#fff; }}
summary {{ cursor:pointer; font-weight:600; }}
.note {{ color:var(--muted); font-size:13px; }}
.ok {{ color:var(--good); }}
code {{ background:#f1f5f9; padding:1px 5px; border-radius:4px; }}
button {{ padding:6px 12px; border:1px solid var(--line); border-radius:6px; background:#fff; cursor:pointer; }}
</style>
</head>
<body>
<div class="wrap">
<h1>guoba 阶梯并发压测报告</h1>
<div class="sub">RUN_ID <code>{e(summary['run_id'])}</code> · 本页离线可打开，样式与脚本均内联，不引用外部 CDN。</div>

<div class="card banner">
<div class="kv">
<div><b>base-url</b><br>{e(env['base_url'])}</div>
<div><b>环境标识</b><br>{e(env['environment_label'])}</div>
<div><b>执行时间</b><br>{e(env['executed_at'])}</div>
<div><b>Python</b><br>{e(env['python_version'])}</div>
<div><b>被测场景</b><br>{e(', '.join(s['name'] for s in summary['effective_config']['scenarios']))}</div>
<div><b>部署 SHA</b><br>{e(env['deployed_sha'])}{'（' + e(env['deployed_sha_note']) + '）' if env.get('deployed_sha_note') else ''}</div>
<div><b>工作区 HEAD（仅供参考）</b><br>{e(env['workspace_git_head'])}</div>
</div>
</div>

<div class="card">
<h2 style="margin-top:0">总体结果</h2>
<div class="kv">
<div><b>总请求数</b><br>{e(overall['total_requests'])}</div>
<div><b>成功 / 失败</b><br>{e(overall['success'])} / {e(overall['failed'])}</div>
<div><b>错误率</b><br>{e(overall['error_rate'])}</div>
<div><b>总吞吐</b><br>{e(overall['throughput_rps'])} req/s</div>
<div><b>退出码</b><br>{e(summary['exit_code'])}</div>
<div><b>门禁判定</b><br><span class="badge {'badge-fail' if summary['gate_status'].startswith('否决') else ('badge-ok' if summary['gate_status'].startswith('通过') else 'badge-wait')}">{e(summary['gate_status'])}</span></div>
</div>
<p class="note">{e(gate_note)}</p>
</div>

<div class="card">
<h2 style="margin-top:0">吞吐对比</h2>
{''.join(bars)}
</div>

<div class="card scroll">
<h2 style="margin-top:0">分档汇总（链路整体）</h2>
<table>
<thead><tr><th>并发</th><th>请求数</th><th>成功</th><th>失败</th><th>错误率</th><th>吞吐 req/s</th>
<th>min ms</th><th>avg ms</th><th>P50</th><th>P90</th><th>P95</th><th>P99</th><th>max ms</th></tr></thead>
<tbody>{''.join(rows)}</tbody>
</table>
<p class="note">响应时间单位 ms，分位数采用最近秩法；吞吐 = 该档总请求数 / 实际测量时长。</p>
</div>

<div class="card">
<h2 style="margin-top:0">分场景明细</h2>
{''.join(scenario_sections)}
</div>

<div class="card">
<h2 style="margin-top:0">失败留痕</h2>
{''.join(failure_details)}
</div>

<div class="card">
<h2 style="margin-top:0">慢请求留痕</h2>
{''.join(slow_details)}
</div>

<div class="card">
<h2 style="margin-top:0">产物与复核</h2>
<p><code>summary.json</code>（分档汇总 + 环境标识） · <code>raw-results.json</code>（请求级采样明细）</p>
<p class="note">token 等敏感信息不写入任何产物；raw 明细为采样，统计指标基于全部请求。</p>
<button id="toggleMeta" type="button">显示 / 隐藏原始 JSON 摘要</button>
<pre id="meta" style="display:none;white-space:pre-wrap;font-size:12px">{e(json.dumps(summary, ensure_ascii=False, indent=2)[:8000])}</pre>
</div>
</div>
<script>
(function () {{
  var btn = document.getElementById('toggleMeta');
  var meta = document.getElementById('meta');
  if (btn && meta) {{
    btn.addEventListener('click', function () {{
      meta.style.display = (meta.style.display === 'none') ? 'block' : 'none';
    }});
  }}
}})();
</script>
</body>
</html>
"""


def write_outputs(out_dir: Path, summary: dict[str, Any], raw: dict[str, Any]) -> None:
    out_dir.mkdir(parents=True, exist_ok=False)
    (out_dir / "summary.json").write_text(
        json.dumps(summary, ensure_ascii=False, indent=2) + "\n", encoding="utf-8"
    )
    (out_dir / "raw-results.json").write_text(
        json.dumps(raw, ensure_ascii=False, indent=2) + "\n", encoding="utf-8"
    )
    (out_dir / "report.html").write_text(build_html(summary, raw), encoding="utf-8")


# --------------------------------------------------------------------------- #
# 参数与配置
# --------------------------------------------------------------------------- #
def parse_args(argv: list[str] | None = None) -> argparse.Namespace:
    parser = argparse.ArgumentParser(description="guoba 标准库阶梯并发压测工具")
    default_config = Path(__file__).resolve().with_name("scenarios.json")
    parser.add_argument("--config", default=str(default_config), help="场景配置 JSON 路径")
    parser.add_argument("--base-url", help="覆盖配置中的 base_url")
    parser.add_argument(
        "--concurrency", help="覆盖并发阶梯，逗号分隔，如 10,50,100,200"
    )
    parser.add_argument("--duration", type=float, help="覆盖所有档位的测量时长（秒）")
    parser.add_argument("--warmup", type=int, help="覆盖每档 warmup 请求数")
    parser.add_argument("--scenarios", help="仅运行指定场景，逗号分隔，如 health,hello")
    parser.add_argument("--run-id", help="覆盖 RUN_ID（默认 YYYYMMDD-HHMMSS）")
    parser.add_argument("--output-dir", help="覆盖输出根目录")
    parser.add_argument("--raw-sample-limit", type=int, help="覆盖每档每类请求明细采样上限")
    parser.add_argument(
        "--trace-inject", dest="trace_inject", action="store_true", default=None,
        help="每请求注入唯一 W3C traceparent（默认开启；用 --no-trace-inject 关闭）",
    )
    parser.add_argument(
        "--no-trace-inject", dest="trace_inject", action="store_false",
        help="关闭 traceparent 注入，回到旧行为",
    )
    parser.add_argument(
        "--slow-sample-threshold-ms", type=float, default=None,
        help="慢请求必留阈值（ms，默认 100；0 表示关闭慢请求必留）",
    )
    parser.add_argument(
        "--error-rate-threshold",
        type=float,
        help="覆盖错误率阈值（如 0.01=1%%）；不传则沿用配置，配置为 null 表示阈值未建立",
    )
    return parser.parse_args(argv)


def load_config(path: Path) -> dict[str, Any]:
    try:
        data = json.loads(path.read_text(encoding="utf-8"))
    except FileNotFoundError as exc:
        raise SystemExit(f"[配置错误] 找不到配置文件：{path}") from exc
    except json.JSONDecodeError as exc:
        raise SystemExit(f"[配置错误] JSON 解析失败：{path}: {exc}") from exc
    if not isinstance(data, dict):
        raise SystemExit("[配置错误] 配置根节点必须是对象")
    for key in ("base_url", "scenarios", "stages"):
        if key not in data:
            raise SystemExit(f"[配置错误] 缺少必填键：{key}")
    if not data["scenarios"] or not data["stages"]:
        raise SystemExit("[配置错误] scenarios 与 stages 不能为空")
    return data


def apply_overrides(cfg: dict[str, Any], args: argparse.Namespace) -> dict[str, Any]:
    if args.base_url:
        cfg["base_url"] = args.base_url.rstrip("/")
    if args.scenarios:
        wanted = {name.strip() for name in args.scenarios.split(",") if name.strip()}
        cfg["scenarios"] = [s for s in cfg["scenarios"] if s["name"] in wanted]
        if not cfg["scenarios"]:
            raise SystemExit(f"[配置错误] --scenarios 未匹配任何场景：{args.scenarios}")
    if args.concurrency:
        try:
            levels = [int(x.strip()) for x in args.concurrency.split(",") if x.strip()]
        except ValueError as exc:
            raise SystemExit("[配置错误] --concurrency 必须为逗号分隔的整数") from exc
        if not levels or any(n <= 0 for n in levels):
            raise SystemExit("[配置错误] --concurrency 必须为正整数列表")
        stages = cfg["stages"]
        cfg["stages"] = [
            {**stages[i % len(stages)], "concurrency": n} for i, n in enumerate(levels)
        ]
    if args.duration is not None:
        if args.duration <= 0:
            raise SystemExit("[配置错误] --duration 必须为正数")
        cfg["stages"] = [{**s, "duration_seconds": args.duration} for s in cfg["stages"]]
    if args.warmup is not None:
        if args.warmup < 0:
            raise SystemExit("[配置错误] --warmup 不能为负数")
        cfg["warmup_requests"] = args.warmup
    if args.raw_sample_limit is not None:
        if args.raw_sample_limit < 1:
            raise SystemExit("[配置错误] --raw-sample-limit 必须为正整数")
        cfg["raw_sample_limit"] = args.raw_sample_limit
    if args.trace_inject is not None:
        cfg["trace_inject"] = args.trace_inject
    if args.slow_sample_threshold_ms is not None:
        if args.slow_sample_threshold_ms < 0:
            raise SystemExit("[配置错误] --slow-sample-threshold-ms 不能为负数")
        cfg["slow_sample_threshold_ms"] = args.slow_sample_threshold_ms
    if args.error_rate_threshold is not None:
        if not 0 <= args.error_rate_threshold <= 1:
            raise SystemExit("[配置错误] --error-rate-threshold 取值须在 0~1 之间")
        cfg["error_rate_threshold"] = args.error_rate_threshold
    return cfg


def resolve_output_dir(cfg: dict[str, Any], args: argparse.Namespace) -> Path:
    value = args.output_dir or cfg.get("output_dir", "tests/reports")
    path = Path(value)
    return path if path.is_absolute() else (REPO_ROOT / path)


def main(argv: list[str] | None = None) -> int:
    args = parse_args(argv)
    config_path = Path(args.config).resolve()
    cfg = apply_overrides(load_config(config_path), args)

    base_url = str(cfg["base_url"]).rstrip("/")
    target = parse_target(base_url)

    scenarios = cfg["scenarios"]
    names = [s.get("name") for s in scenarios]
    if any(not name for name in names) or len(set(names)) != len(names):
        raise SystemExit("[配置错误] 每个场景须有唯一非空 name")
    for scenario in scenarios:
        if not str(scenario.get("path", "")).startswith("/"):
            raise SystemExit(f"[配置错误] 场景 {scenario['name']} 的 path 须以 / 开头")

    stages = cfg["stages"]
    for stage in stages:
        if int(stage.get("concurrency", 0)) <= 0:
            raise SystemExit("[配置错误] 每档 concurrency 必须为正整数")
        if float(stage.get("duration_seconds", 0)) <= 0:
            raise SystemExit("[配置错误] 每档 duration_seconds 必须为正数")

    timeout = float(cfg.get("request_timeout_seconds", 10))
    warmup_count = int(cfg.get("warmup_requests", 0))
    sample_limit = int(cfg.get("raw_sample_limit", 200))
    threshold = cfg.get("error_rate_threshold", None)
    # 默认开启 traceparent 注入、慢请求必留阈值 100ms；--no-trace-inject / --slow-sample-threshold-ms 0 可关闭。
    trace_inject = bool(cfg.get("trace_inject", True))
    slow_threshold_ms = float(cfg.get("slow_sample_threshold_ms", 100.0))

    run_id = args.run_id or now_stamp()
    out_dir = resolve_output_dir(cfg, args) / run_id
    if out_dir.exists():
        raise SystemExit(f"[运行错误] 输出目录已存在，拒绝覆盖：{out_dir}")

    print(f"[loadtest] RUN_ID={run_id}")
    print(f"[loadtest] base_url={base_url} 环境={cfg.get('environment_label', '未标注')}")
    print(f"[loadtest] 场景={names} 阶梯={[s['concurrency'] for s in stages]}")
    print(f"[loadtest] 每档时长={[s['duration_seconds'] for s in stages]}s warmup={warmup_count}")
    print(f"[loadtest] trace_inject={trace_inject} 慢请求必留阈值={slow_threshold_ms}ms（0=关闭）")

    summary_stages: list[dict[str, Any]] = []
    raw_stages: list[dict[str, Any]] = []
    all_success = 0
    all_failed = 0
    all_elapsed = 0.0

    try:
        for index, stage in enumerate(stages, start=1):
            print(f"[loadtest] 第 {index}/{len(stages)} 档：并发 {stage['concurrency']}，"
                  f"时长 {stage['duration_seconds']}s ...")
            stage_summary, stage_raw = run_stage(
                index, stage, target, scenarios, timeout, warmup_count, sample_limit,
                slow_threshold_ms, trace_inject,
            )
            summary_stages.append(stage_summary)
            raw_stages.append(stage_raw)
            overall = stage_summary["overall"]
            all_success += overall["success"]
            all_failed += overall["failed"]
            all_elapsed += overall["elapsed_seconds"]
            print(
                f"[loadtest]   请求={overall['total_requests']} 失败={overall['failed']} "
                f"错误率={overall['error_rate']} 吞吐={overall['throughput_rps']}req/s "
                f"P95={overall['latency_ms']['p95_ms']}ms"
            )
    except KeyboardInterrupt:
        print("[loadtest] 收到中断，不产出不完整报告。", file=sys.stderr)
        return 2
    except Exception as exc:
        print(f"[loadtest] 运行异常：{type(exc).__name__}: {exc}", file=sys.stderr)
        return 2

    threshold_exceeded = (
        threshold is not None
        and any(s["overall"]["error_rate"] > float(threshold) for s in summary_stages)
    )
    hard_fail = all_failed > 0
    exit_code = 1 if (hard_fail or threshold_exceeded) else 0
    if hard_fail or threshold_exceeded:
        gate_status = "否决（存在请求失败或错误率超阈值）"
    elif threshold is None:
        gate_status = "未判定（阈值未建立，待架构师与测试工程师共同确认）"
    else:
        gate_status = f"通过（按已配置阈值 {threshold}）"

    # 总体只给计数/错误率/吞吐；分位数以分档表为准，避免跨并发档位混合造成误读。
    overall_summary = metrics_block(array("d"), all_success, all_failed, all_elapsed)
    overall_summary["latency_ms"] = {
        "count": None,
        "min_ms": None,
        "avg_ms": None,
        "p50_ms": None,
        "p90_ms": None,
        "p95_ms": None,
        "p99_ms": None,
        "max_ms": None,
        "note": "总体分位数不汇总，见分档表；避免跨并发档位混合造成误读。",
    }

    deployed_sha = cfg.get("deployed_sha")
    summary: dict[str, Any] = {
        "run_id": run_id,
        "environment": {
            "base_url": base_url,
            "environment_label": cfg.get("environment_label", "未标注"),
            "executed_at": iso_now(),
            "python_version": platform.python_version(),
            "platform": platform.platform(),
            "workspace_git_head": workspace_git_head(),
            "deployed_sha": deployed_sha,
            "deployed_sha_note": (
                "配置未提供；只读 GET 无法获取，工作区 HEAD 仅供参考，不代表已部署镜像"
                if not deployed_sha
                else "由配置提供，未独立核验"
            ),
        },
        "thresholds": {
            "error_rate": threshold,
            "status": (
                "待架构师与测试工程师共同确认"
                if threshold is None
                else "已配置阈值，按配置判定"
            ),
            "source": "05-01 §2.3 上线准入：阈值未建立时记录实测值并共同签字确认",
        },
        "effective_config": {
            "base_url": base_url,
            "environment_label": cfg.get("environment_label", "未标注"),
            "request_timeout_seconds": timeout,
            "warmup_requests": warmup_count,
            "raw_sample_limit": sample_limit,
            "trace_inject": trace_inject,
            "slow_sample_threshold_ms": slow_threshold_ms,
            "scenarios": scenarios,
            "stages": stages,
        },
        "overall": overall_summary,
        "exit_code": exit_code,
        "gate_status": gate_status,
        "thresholds_exceeded": threshold_exceeded,
        "hard_fail": hard_fail,
        "stages": summary_stages,
    }
    raw: dict[str, Any] = {
        "run_id": run_id,
        "base_url": base_url,
        "environment_label": cfg.get("environment_label", "未标注"),
        "executed_at": summary["environment"]["executed_at"],
        "python_version": platform.python_version(),
        "trace_inject": trace_inject,
        "slow_sample_threshold_ms": slow_threshold_ms,
        "note": (
            "请求级明细为采样产物；token 等敏感信息不写入。"
            "trace_inject=true 时 trace_id 为客户端注入的 trace-id，可与 ES trace.id 精确关联；"
            "slow_samples 为慢请求全量保留。"
        ),
        "stages": raw_stages,
    }

    write_outputs(out_dir, summary, raw)
    print(f"[loadtest] 产物目录：{out_dir}")
    print(f"[loadtest] 退出码={exit_code} 门禁={gate_status}")
    return exit_code


if __name__ == "__main__":
    sys.exit(main())
