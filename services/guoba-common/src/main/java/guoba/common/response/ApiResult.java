package guoba.common.response;

import guoba.common.context.TraceContext;
import guoba.common.exception.ErrorCode;
import guoba.common.exception.ErrorCodes;

import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * 统一返回结构（03-03 §2.1）：code / message / data / traceId / timestamp 五字段必返。
 *
 * <p>{@code code = 0} 为成功，其余按错误码处理；{@code traceId} 与 {@code timestamp}
 * 由框架读取链路上下文填充，调用方不应手工传入。</p>
 */
public record ApiResult<T>(int code, String message, T data, String traceId, String timestamp) {

    public static <T> ApiResult<T> ok(T data) {
        return new ApiResult<>(ErrorCodes.SUCCESS.code(), ErrorCodes.SUCCESS.message(),
                data == null ? emptyData() : data, TraceContext.traceId(), TraceContext.timestamp());
    }

    /** 空 data 返回 {}，不是 null（03-03 §2.1）。 */
    public static ApiResult<Map<String, Object>> ok() {
        return ok(Collections.emptyMap());
    }

    public static <T> ApiResult<T> fail(ErrorCode errorCode) {
        return fail(errorCode, errorCode.message(), null);
    }

    public static <T> ApiResult<T> fail(ErrorCode errorCode, T data) {
        return fail(errorCode, errorCode.message(), data);
    }

    public static <T> ApiResult<T> fail(ErrorCode errorCode, String message, T data) {
        return new ApiResult<>(errorCode.code(), message, data, TraceContext.traceId(), TraceContext.timestamp());
    }

    /** JSR303 分组校验失败：40001 + data.fieldErrors（03-03 §2.4）。 */
    public static ApiResult<Map<String, List<FieldError>>> validationFailed(List<FieldError> fieldErrors) {
        return fail(ErrorCodes.PARAM_INVALID, ErrorCodes.PARAM_INVALID.message(),
                Collections.singletonMap("fieldErrors", fieldErrors));
    }

    /** record 不可变；上下文回填/覆盖时生成新实例，供 Advice 与 Feign 透传下游 traceId 使用。 */
    public ApiResult<T> withContext(String traceId, String timestamp) {
        return new ApiResult<>(code, message, data, traceId, timestamp);
    }

    @SuppressWarnings("unchecked")
    private static <T> T emptyData() {
        return (T) Collections.emptyMap();
    }
}
