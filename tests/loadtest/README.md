# guoba 阶梯并发压测工具（标准库版）

零外部依赖的只读 HTTP 压测工具，用于建立链路吞吐与响应时间基线。仅用 Python 3 标准库：`http.client`（keep-alive 连接复用，见下）、`urllib.parse`、`concurrent.futures`、`argparse`、`json`、`statistics`、`time`、`datetime`、`pathlib`、`subprocess`（仅取工作区 git HEAD，失败时忽略）、`array`、`math`、`html`。**禁止 pip 安装任何依赖。**

> 为什么不用 `urllib.request`：它每次请求新建 TCP 连接，在 Windows 上高并发会触发 `WinError 10048`（临时端口/TIME_WAIT 耗尽），失败来自负载生成器而非被测服务，数据不可用。改用同为标准库的 `http.client`，每个 worker 复用一条 keep-alive 连接，服务端返回 `Connection: close` 或连接异常时自动重建。

## 前置条件

1. Python 3.9+（实测 3.13.14）。无需 virtualenv，无需 pip install。
2. 被测环境可达，且已确认是 `test` 环境；**不得对 prod 执行**。
3. 场景均为只读 GET，不构造、不写入业务数据。
4. 在仓库根目录运行（相对 `output_dir` 以仓库根为基准；也可传绝对路径）。

## 运行命令

```bash
# 默认：按 scenarios.json 跑 10/50/100/200 四档，每档 30s
python3 tests/loadtest/loadtest.py

# 冒烟：并发 2、时长 3s、warmup 4，先验证断言与产物
python3 tests/loadtest/loadtest.py --concurrency 2 --duration 3 --warmup 4

# 换环境：只改配置或命令行参数，不改代码
python3 tests/loadtest/loadtest.py --base-url http://<host>:<port>

# 只跑单个场景；指定输出根目录
python3 tests/loadtest/loadtest.py --scenarios health --output-dir tests/reports

# 日志关联轮次：每请求注入唯一 W3C traceparent + 慢请求（>100ms）全量保留
python3 tests/loadtest/loadtest.py --duration 60 --slow-sample-threshold-ms 100

# 回到旧行为（不注入 traceparent、不保留慢请求）
python3 tests/loadtest/loadtest.py --no-trace-inject --slow-sample-threshold-ms 0

# 将来阈值经签字确认后，注入阈值让工具做硬门禁
python3 tests/loadtest/loadtest.py --error-rate-threshold 0.01
```

> **默认行为**：`--trace-inject` 默认开启（每请求注入唯一 W3C traceparent），`--slow-sample-threshold-ms` 默认 100ms。两者都不传即可获得日志关联能力；用 `--no-trace-inject` / `--slow-sample-threshold-ms 0` 关闭，其行为与改造前一致。

每次运行生成独立目录 `tests/reports/<RUN_ID>/`（`RUN_ID = YYYYMMDD-HHMMSS`），已存在则拒绝覆盖，防止数据被冲掉。

## 环境切换

优先级：**命令行参数 > `scenarios.json`**。换环境只改 `base_url` / `environment_label`（或临时用 `--base-url`）。`environment_label` 与 `base_url` 会写入每份产物，防止打错环境。`deployed_sha` 若可从部署记录获取，手工填入配置；未填时产物记录 `null` 并注明「工作区 HEAD 仅供参考，不代表已部署镜像」。

## 配置说明（scenarios.json）

| 键 | 含义 |
| :--- | :--- |
| `base_url` | 被测入口，如 `http://192.168.1.6:30080` |
| `environment_label` | 环境标识，写入产物横幅 |
| `deployed_sha` | 部署 SHA；无法获取填 `null`，不要猜测 |
| `output_dir` | 输出根目录，相对路径以仓库根为基准 |
| `request_timeout_seconds` | 单请求超时（秒），到点记失败并继续 |
| `warmup_requests` | 每档正式测量前的预热请求数，不计入指标 |
| `raw_sample_limit` | 每档「成功/失败」明细各保留上限，防止 raw 文件过大 |
| `trace_inject` | 可选，默认 `true`：每请求注入唯一 W3C traceparent，请求级 `trace_id` 记为注入值；`false` 回到旧行为（仅从响应取 traceId） |
| `slow_sample_threshold_ms` | 可选，默认 `100`：慢请求必留阈值（ms）；`0` 表示关闭慢请求必留 |
| `error_rate_threshold` | 错误率阈值（0~1）；`null` = 阈值未建立，只记录实测值 |
| `stages[].concurrency` | 该档并发虚拟用户数 |
| `stages[].duration_seconds` | 该档测量窗口时长（秒） |
| `scenarios[]` | 场景名、方法、路径、声明式断言 |

声明式断言支持：`http_status`（期望 HTTP 状态码）、`json_equals`（点分路径取值相等，如 `data.status`）、`json_nonempty`（字段存在且非空）、`json_present`（字段存在）。断言失败原因逐条记录。

## 负载模型与指标口径

- **闭环模型**：每个并发 worker 在测量窗口内按 `scenarios` 顺序循环发请求（当前为 `health`），不做请求预堆积。因此「打通链路」= 网关健康检查；新增经网关到下游服务的只读场景后，链路按 `scenarios` 数组顺序自动扩展。
- **并发 = worker 数**；每个 worker 独占一条复用的 keep-alive 连接（首请求建连，后续复用）。连接被服务端关闭或异常时重建，重建当次请求计为失败并留痕。
- **吞吐 = 该档总请求数 / 该档实际测量时长**（非配置时长）。
- **错误率 = 失败数 / 总请求数**；失败含 HTTP 非期望状态、断言不通过、JSON 解析失败、超时与连接异常。
- **响应时间** = 单请求从发起到读完响应的墙钟耗时（ms）。分位数用**最近秩法**：`rank = ceil(p/100 × n)`，取排序后第 `rank` 个值。
- **总体分位数不汇总**：跨并发档位混合无意义，分位数只看分档表。
- **采样**：统计指标基于全部请求；`raw-results.json` 只保留采样明细（成功/失败各上限 `raw_sample_limit`），失败原因计数为全量。
- **traceparent 注入**：`trace_inject=true`（默认）时每请求生成唯一 W3C `traceparent`（`00-<32hex trace-id>-<16hex span-id>-01`），trace-id 每请求唯一、绝不复用。请求级 `trace_id` 即本次注入值，可用 ES `trace.id` 精确关联网关与被测服务日志；`response_trace_id` 为响应头/响应体返回值，`trace_id_match` 标记两者是否一致。
- **慢请求必留**：`slow_sample_threshold_ms > 0` 时，elapsed 超过阈值的请求全量写入 `slow_samples`（不受 `raw_sample_limit` 限制）；`slow_request_count` 为该档全量慢请求计数。阈值为 0 时关闭。

## 断言与退出码

| 退出码 | 含义 |
| ---: | :--- |
| 0 | 全部请求断言通过，且未超过已配置阈值（阈值未建立时仍为「待确认」，不等于门禁通过） |
| 1 | 任一档存在请求失败，或错误率超过已配置阈值 |
| 2 | 配置错误 / 环境参数错误 / 运行期异常 / 用户中断 |

单请求失败只记录 HTTP 状态、异常类型、traceId 与失败原因，**不中断整档**。每档结束后打印请求数、失败数、错误率、吞吐与 P95。

> 阈值未建立时按 `05-01` §2.3 记录实测值并标注「待架构师与测试工程师共同确认」；工具不自行宣称达标，门禁结论以 `docs/05-质量记录/04-性能压测报告.md` 为准。

## 产物

`tests/reports/<RUN_ID>/`：

| 文件 | 内容 |
| :--- | :--- |
| `summary.json` | 环境标识、有效配置（含 `trace_inject` / `slow_sample_threshold_ms`）、分档汇总（含 `slow_request_count`）、分场景汇总、退出码、门禁状态 |
| `raw-results.json` | 请求级采样明细（含 `trace_id` / `traceparent` / `response_trace_id` / `trace_id_match`）、`slow_samples`（慢请求全量）、失败原因计数、环境标识（可复核） |
| `report.html` | 离线可视化，内联 CSS/JS，无外部 CDN；含吞吐条形图、分档表、失败留痕与慢请求留痕表 |

`tests/reports/.gitignore` 内容为 `*`：`tests/reports/` 下原始产物默认不入库，需要引用时在报告的 docs 文档中写明结论与 RUN_ID。

## 日志关联（ES 按 trace.id 复核）

`trace_inject=true` 时每个请求注入唯一 traceparent，可用 ES REST API 按 `trace.id` 精确关联网关与被测服务日志（`path` / `service.name` 为过滤维度，`durationMs` 为服务端分段耗时）：

- 网关段：`service.name=guoba-gateway`、`path` 取 `scenarios[].path`（当前为 `/actuator/health`），`durationMs` 含网关转发与下游往返。网关访问日志对 `/actuator` 开头路径跳过（见 `GatewayAccessLogFilter`），故当前 `health` 场景在 ES 无访问日志，只能看客户端指标；需在 `scenarios.json` 配置非 `/actuator` 的只读业务场景后，方可在 ES 复核网关访问日志。
- 下游服务段：`service.name` 与 `path` 取实际转发的下游服务及路径，`durationMs` 为下游服务处理耗时。
- 同一 `trace.id` 下两段配对：网关 `durationMs` − 下游 `durationMs` ≈ 网关转发开销；客户端 `elapsed_ms` 还含网络与客户端开销。

复核慢请求：从 `raw-results.json` 的 `slow_samples` 取 `trace_id`，在 ES 以 `trace.id` 精确查询并拼出两段耗时。字段缺失或日志量不足时如实写「未判定 / 数据不足」，不得推断成结论。

## 复用方式

换环境/换接口：**只改 `scenarios.json` 的 `base_url`、`environment_label`、`scenarios[].path/assertions`、`stages`**，或临时加对应命令行参数；无需改代码。新增场景只需在 `scenarios` 数组追加一项并声明断言，工具按数组顺序组成链路。
