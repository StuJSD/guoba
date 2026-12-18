package guoba.common.exception;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/** 错误码表（03-03 §2.2）：5 位数字，前 4 位定段、末 2 位定原因，新增码只在本段顺延。 */
public enum ErrorCodes implements ErrorCode {

    SUCCESS(0, "ok", 200, false),

    PARAM_INVALID(40001, "参数校验失败", 200, false),
    ENUM_INVALID(40002, "枚举值非法", 200, false),

    UNAUTHORIZED(40101, "未登录或登录已失效", 401, false),
    FORBIDDEN(40301, "无权限访问", 403, false),

    NOT_FOUND(40401, "资源不存在", 200, false),

    CONFLICT(40901, "业务冲突，请稍后重试", 200, false),
    IDEMPOTENCY_CONFLICT(40902, "幂等键重复且参数不一致", 200, false),
    DUPLICATE_REGISTER(40903, "重复注册", 200, false),

    RATE_LIMITED(42901, "请求过频，请稍后重试", 429, false),

    INTERNAL_ERROR(50001, "系统繁忙，请稍后重试", 500, true);

    private static final Map<Integer, ErrorCode> INDEX = new HashMap<>();

    static {
        for (ErrorCode value : values()) {
            INDEX.put(value.code(), value);
        }
    }

    private final int code;
    private final String message;
    private final int httpStatus;
    private final boolean logStack;

    ErrorCodes(int code, String message, int httpStatus, boolean logStack) {
        this.code = code;
        this.message = message;
        this.httpStatus = httpStatus;
        this.logStack = logStack;
    }

    @Override
    public int code() {
        return code;
    }

    @Override
    public String message() {
        return message;
    }

    @Override
    public int httpStatus() {
        return httpStatus;
    }

    @Override
    public boolean logStack() {
        return logStack;
    }

    public static Optional<ErrorCode> fromCode(int code) {
        return Optional.ofNullable(INDEX.get(code));
    }

    /**
     * Feign 解码下游未知码时的兜底：按码段推断 HTTP 状态，5 开头按系统错误处理。
     */
    public static ErrorCode infer(int code, String message) {
        return fromCode(code).orElseGet(() -> {
            int prefix = code / 100;
            int httpStatus = switch (prefix) {
                case 401 -> 401;
                case 403 -> 403;
                case 429 -> 429;
                case 500 -> 500;
                default -> 200;
            };
            return SimpleErrorCode.of(code, message, httpStatus, prefix == 500);
        });
    }

    /** 兼容 Arrays.stream(values()) 的调用方，返回不可变码表副本。 */
    public static ErrorCode[] all() {
        return Arrays.copyOf(values(), values().length);
    }
}
