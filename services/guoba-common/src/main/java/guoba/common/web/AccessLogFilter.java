package guoba.common.web;

import guoba.common.context.TraceContext;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.jspecify.annotations.NullMarked;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.concurrent.TimeUnit;

/**
 * 访问日志：在请求结束时记录 method、path、status、耗时与 traceId（03-03 §2）。
 *
 * <p>排在 {@link TraceContextFilter} 之后（更内层）：进入时 MDC 已写入 traceId，
 * 输出时 TraceContextFilter 的 finally 尚未清除；状态码取自请求结束时的 response，
 * 全局异常处理转换后的最终结果也能被记录。</p>
 *
 * <p>只记路径，不记 query / body，避免 token、密码等参数进入日志。</p>
 */
@Slf4j
@NullMarked
@Order(Ordered.HIGHEST_PRECEDENCE + 20)
public class AccessLogFilter extends OncePerRequestFilter {

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = pathWithinApplication(request);
        return path.startsWith("/actuator") || "/health".equals(path);
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        long start = System.nanoTime();
        try {
            filterChain.doFilter(request, response);
        } finally {
            String path = pathWithinApplication(request);
            long durationMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - start);
            log.atInfo()
                    .addKeyValue("method", request.getMethod())
                    .addKeyValue("path", path)
                    .addKeyValue("status", response.getStatus())
                    .addKeyValue("durationMs", durationMs)
                    .addKeyValue("traceId", TraceContext.traceId())
                    .setMessage("http access %s %s %d %dms"
                            .formatted(request.getMethod(), path, response.getStatus(), durationMs))
                    .log();
        }
    }

    private static String pathWithinApplication(HttpServletRequest request) {
        String uri = request.getRequestURI();
        String contextPath = request.getContextPath();
        return contextPath != null && !contextPath.isEmpty() && uri.startsWith(contextPath)
                ? uri.substring(contextPath.length())
                : uri;
    }
}
