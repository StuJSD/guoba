package guoba.common.exception;

/** 系统级异常：保留完整堆栈，由全局处理器记录日志并对外固定为 50001。 */
public class SystemException extends RuntimeException {

    public SystemException(String message, Throwable cause) {
        super(message, cause);
    }

    public SystemException(Throwable cause) {
        super(ErrorCodes.INTERNAL_ERROR.message(), cause);
    }
}
