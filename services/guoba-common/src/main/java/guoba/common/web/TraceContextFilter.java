package guoba.common.web;

import guoba.common.context.TraceContext;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.MDC;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * 下游服务只读透传网关注入的 X-Trace-Id 并写入 MDC（03-03 §2.6）。
 * 请求头缺失时保留 Micrometer 已有 traceId；二者都没有才生成临时值（仅本地/dev 兜底）。
 */
// 排在 ServerHttpObservationFilter（HIGHEST_PRECEDENCE）之后，避免 Micrometer 覆盖网关注入的 traceId。
@Order(Ordered.HIGHEST_PRECEDENCE + 10)
public class TraceContextFilter extends OncePerRequestFilter {

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        String incoming = request.getHeader(TraceContext.TRACE_ID_HEADER);
        if (StringUtils.hasText(incoming)) {
            MDC.put(TraceContext.MDC_TRACE_ID, incoming);
            response.setHeader(TraceContext.TRACE_ID_HEADER, incoming);
        } else if (!StringUtils.hasText(MDC.get(TraceContext.MDC_TRACE_ID))) {
            MDC.put(TraceContext.MDC_TRACE_ID, TraceContext.traceId());
        }
        try {
            filterChain.doFilter(request, response);
        } finally {
            MDC.remove(TraceContext.MDC_TRACE_ID);
        }
    }
}
