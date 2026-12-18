package guoba.common.exception;

/** 用于 Feign 下游未知错误码或临时错误的轻量实现。 */
public record SimpleErrorCode(int code, String message, int httpStatus, boolean logStack) implements ErrorCode {

    public static SimpleErrorCode of(int code, String message, int httpStatus, boolean logStack) {
        return new SimpleErrorCode(code, message, httpStatus, logStack);
    }
}
