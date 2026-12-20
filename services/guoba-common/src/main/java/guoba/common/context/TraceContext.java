package guoba.common.context;

import guoba.common.jackson.GuobaFormatModule;
import org.slf4j.MDC;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.UUID;

/** 链路上下文读取：traceId 由网关生成并注入，下游只读透传（03-03 §2.6）。 */
public final class TraceContext {

    public static final String TRACE_ID_HEADER = "X-Trace-Id";
    public static final String MDC_TRACE_ID = "traceId";

    private TraceContext() {
    }

    /**
     * 优先取 MDC（Micrometer 或 TraceContextFilter 写入）；本地无网关时生成 32 位 W3C traceId 兜底，
     * 生产环境必须由网关注入 X-Trace-Id，否则链路无法串联。
     */
    public static String traceId() {
        String traceId = MDC.get(MDC_TRACE_ID);
        if (traceId == null || traceId.isBlank()) {
            traceId = UUID.randomUUID().toString().replace("-", "");
            MDC.put(MDC_TRACE_ID, traceId);
        }
        return traceId;
    }

    /** yyyy/MM/dd HH:mm:ss 北京时间时间戳，如 2026/12/05 10:00:00（03-03 §2.1）。 */
    public static String timestamp() {
        return LocalDateTime.now(GuobaFormatModule.ZONE)
                .format(DateTimeFormatter.ofPattern(GuobaFormatModule.DATE_TIME_PATTERN));
    }
}
