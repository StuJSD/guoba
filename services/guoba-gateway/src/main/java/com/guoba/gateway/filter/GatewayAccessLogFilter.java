package com.guoba.gateway.filter;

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

import java.util.concurrent.TimeUnit;

/**
 * 网关访问日志：记录入口请求的 method / path / status / 耗时 / traceId，以及命中的路由与目标 URI。
 * 排在 {@link TraceHeaderGlobalFilter} 之后，读取其注入的 X-Trace-Id。
 * 与下游 AccessLogFilter 同属一次请求，靠 traceId 关联，视角分别是入口与后端服务。
 */
@Slf4j
@NullMarked
@Component
public class GatewayAccessLogFilter implements GlobalFilter, Ordered {

    private static final String TRACE_ID_HEADER = "X-Trace-Id";

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        String path = exchange.getRequest().getPath().value();
        if (path.startsWith("/actuator") || "/health".equals(path)) {
            return chain.filter(exchange);
        }

        long start = System.nanoTime();
        String method = exchange.getRequest().getMethod().name();
        String traceId = exchange.getRequest().getHeaders().getFirst(TRACE_ID_HEADER);

        return chain.filter(exchange).doFinally(signal -> {
            Route route = exchange.getAttribute(ServerWebExchangeUtils.GATEWAY_ROUTE_ATTR);
            HttpStatusCode status = exchange.getResponse().getStatusCode();
            int statusCode = status == null ? 0 : status.value();
            long durationMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - start);
            String routeId = route == null ? "" : route.getId();
            String target = route == null ? "" : route.getUri().toString();
            String resolvedTraceId = traceId == null ? "" : traceId;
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
    }

    @Override
    public int getOrder() {
        return Ordered.HIGHEST_PRECEDENCE + 10;
    }
}
