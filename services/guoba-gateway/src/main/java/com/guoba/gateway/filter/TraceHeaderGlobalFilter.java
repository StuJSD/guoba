package com.guoba.gateway.filter;

import io.micrometer.tracing.Tracer;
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
 * 链路首跳统一 traceId（03-03 §2.6、03-08 §5.1）：优先取 Micrometer 当前 span 的 traceId（响应体即取此值），
 * 同时写入 X-Trace-Id 与标准 W3C traceparent，使网关日志、响应体、下游服务日志按同一个值关联。
 * Micrometer span 尚未建立时（观察过滤器顺序靠后）沿用入站 traceparent / X-Trace-Id，都没有才生成新值。
 */
@NullMarked
@Component
public class TraceHeaderGlobalFilter implements GlobalFilter, Ordered {

    private static final String TRACE_ID_HEADER = "X-Trace-Id";
    private static final String TRACEPARENT_HEADER = "traceparent";
    private static final int TRACE_ID_LENGTH = 32;
    private static final int SPAN_ID_LENGTH = 16;

    private final Tracer tracer;

    public TraceHeaderGlobalFilter(Tracer tracer) {
        this.tracer = tracer;
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        String traceId = resolveTraceId(exchange);
        String spanId = UUID.randomUUID().toString().replace("-", "").substring(0, SPAN_ID_LENGTH);
        String traceparent = "00-" + traceId + "-" + spanId + "-01";

        ServerHttpRequest request = exchange.getRequest().mutate()
                .header(TRACE_ID_HEADER, traceId)
                .header(TRACEPARENT_HEADER, traceparent)
                .build();
        exchange.getResponse().beforeCommit(() -> {
            exchange.getResponse().getHeaders().set(TRACE_ID_HEADER, traceId);
            return Mono.empty();
        });
        return chain.filter(exchange.mutate().request(request).build());
    }

    private String resolveTraceId(ServerWebExchange exchange) {
        if (tracer.currentSpan() != null) {
            String fromSpan = tracer.currentSpan().context().traceId();
            if (fromSpan != null && fromSpan.length() == TRACE_ID_LENGTH) {
                return fromSpan;
            }
        }
        String traceparent = exchange.getRequest().getHeaders().getFirst(TRACEPARENT_HEADER);
        if (traceparent != null) {
            String[] parts = traceparent.split("-");
            if (parts.length >= 3 && parts[1].length() == TRACE_ID_LENGTH) {
                return parts[1];
            }
        }
        String traceId = exchange.getRequest().getHeaders().getFirst(TRACE_ID_HEADER);
        if (traceId != null && traceId.length() == TRACE_ID_LENGTH) {
            return traceId;
        }
        return UUID.randomUUID().toString().replace("-", "");
    }

    @Override
    public int getOrder() {
        return Ordered.HIGHEST_PRECEDENCE;
    }
}
