package com.guoba.gateway.filter;

import org.jspecify.annotations.NullMarked;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * 网关注入 X-Trace-Id（03-03 §2.6）：链路首跳生成 32 位 W3C traceId 或从入站请求透传，
 * 下游服务由 guoba-common 只读透传，避免各服务各自生成导致链路断裂。
 */
@NullMarked
@Component
public class TraceHeaderGlobalFilter implements GlobalFilter, Ordered {

    private static final String TRACE_ID_HEADER = "X-Trace-Id";

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        String traceId = exchange.getRequest().getHeaders().getFirst(TRACE_ID_HEADER);
        if (traceId == null || traceId.isBlank()) {
            traceId = UUID.randomUUID().toString().replace("-", "");
        }
        final String resolvedTraceId = traceId;

        ServerHttpRequest request = exchange.getRequest().mutate()
                .header(TRACE_ID_HEADER, resolvedTraceId)
                .build();
        // 下游也可能回写 X-Trace-Id；在响应提交前统一覆盖，避免网关与下游两个值重复出现。
        exchange.getResponse().beforeCommit(() -> {
            exchange.getResponse().getHeaders().set(TRACE_ID_HEADER, resolvedTraceId);
            return Mono.empty();
        });
        return chain.filter(exchange.mutate().request(request).build());
    }

    @Override
    public int getOrder() {
        return Ordered.HIGHEST_PRECEDENCE;
    }
}
