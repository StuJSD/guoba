package com.guoba.gateway.filter;

import io.micrometer.tracing.Tracer;
import lombok.extern.slf4j.Slf4j;
import org.jspecify.annotations.NullMarked;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.cloud.gateway.route.Route;
import org.springframework.cloud.gateway.support.ServerWebExchangeUtils;
import org.springframework.core.Ordered;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.util.Objects;
import java.util.concurrent.TimeUnit;

/**
 * 网关访问日志：记录入口请求的 method / path / status / 耗时 / traceId，以及命中的路由与目标 URI。
 * 排在 {@link TraceHeaderGlobalFilter} 之后，在调用链上捕获 Micrometer 当前 span 的 traceId，
 * 与响应体、下游服务日志取同一个值（03-08 §5.1）；doFinally 中 span 上下文已关闭，不能用 currentSpan。
 */
@Slf4j
@NullMarked
@Component
public class GatewayAccessLogFilter implements GlobalFilter, Ordered {

    private static final String TRACE_ID_HEADER = "X-Trace-Id";

    private final Tracer tracer;

    public GatewayAccessLogFilter(Tracer tracer) {
        this.tracer = tracer;
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        String path = exchange.getRequest().getPath().value();
        if (path.startsWith("/actuator") || "/health".equals(path)) {
            return chain.filter(exchange);
        }

        long start = System.nanoTime();
        String method = exchange.getRequest().getMethod().name();
        return Mono.deferContextual(ctx -> {
            String traceId = tracer.currentSpan() == null
                    ? exchange.getRequest().getHeaders().getFirst(TRACE_ID_HEADER)
                    : Objects.requireNonNull(tracer.currentSpan()).context().traceId();
            final String resolvedTraceId = traceId == null ? "" : traceId;
            return chain.filter(exchange).doFinally(signal -> {
                Route route = exchange.getAttribute(ServerWebExchangeUtils.GATEWAY_ROUTE_ATTR);
                HttpStatusCode status = exchange.getResponse().getStatusCode();
                int statusCode = status == null ? 0 : status.value();
                long durationMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - start);
                String routeId = route == null ? "" : route.getId();
                String target = route == null ? "" : route.getUri().toString();
                log.atInfo()
                        .addKeyValue("method", method)
                        .addKeyValue("path", path)
                        .addKeyValue("status", statusCode)
                        .addKeyValue("durationMs", durationMs)
                        .addKeyValue("traceId", resolvedTraceId)
                        .addKeyValue("routeId", routeId)
                        .addKeyValue("target", target)
                        .setMessage("gateway access %s %s %d %dms traceId=%s -> %s(%s)"
                                .formatted(method, path, statusCode, durationMs, resolvedTraceId, routeId, target))
                        .log();
            });
        });
    }

    @Override
    public int getOrder() {
        return Ordered.HIGHEST_PRECEDENCE + 10;
    }
}
