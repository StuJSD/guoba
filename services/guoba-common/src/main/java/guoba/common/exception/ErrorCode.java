package guoba.common.exception;

/**
 * 错误码元数据。HTTP 状态与业务码分离（03-03 §2.2）：业务异常通常 HTTP 200 + code != 0，
 * 认证/授权/限流/系统错误使用对应 HTTP 状态。
 */
public interface ErrorCode {

    int code();

    String message();

    /** 对外 HTTP 状态码。 */
    int httpStatus();

    /** 是否为需要打印完整堆栈的系统级错误。 */
    boolean logStack();
}
