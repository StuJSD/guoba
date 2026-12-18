package guoba.common.exception;

/**
 * 业务异常：Service 层业务校验失败时使用，由 MVC Advice 统一转换为 ApiResult。
 * 业务异常不打堆栈（writableStackTrace = false），避免日志噪声。
 */
public class BizException extends RuntimeException {

    private final ErrorCode errorCode;
    private final Object data;
    private final String userMessage;
    private String traceId;

    public BizException(ErrorCode errorCode) {
        this(errorCode, null, null, null);
    }

    public BizException(ErrorCode errorCode, Object data) {
        this(errorCode, null, data, null);
    }

    public BizException(ErrorCode errorCode, String userMessage, Object data, Throwable cause) {
        super(userMessage == null ? errorCode.message() : userMessage, cause, true, false);
        this.errorCode = errorCode;
        this.userMessage = userMessage;
        this.data = data;
    }

    public ErrorCode errorCode() {
        return errorCode;
    }

    public Object data() {
        return data;
    }

    /** 对外提示：允许覆盖码表默认文案（如透传下游 message）。 */
    public String userMessage() {
        return userMessage == null ? errorCode.message() : userMessage;
    }

    /** Feign 解码 50001 时保留下游 traceId 向上透传（03-10 错误映射）。 */
    public String traceId() {
        return traceId;
    }

    public BizException withTraceId(String traceId) {
        this.traceId = traceId;
        return this;
    }

    public static BizException of(ErrorCode errorCode) {
        return new BizException(errorCode);
    }

    public static BizException of(ErrorCode errorCode, Object data) {
        return new BizException(errorCode, data);
    }
}
