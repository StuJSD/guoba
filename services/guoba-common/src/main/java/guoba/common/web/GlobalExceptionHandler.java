package guoba.common.web;

import guoba.common.context.TraceContext;
import guoba.common.exception.BizException;
import guoba.common.exception.ErrorCode;
import guoba.common.exception.ErrorCodes;
import guoba.common.response.ApiResult;
import guoba.common.response.FieldError;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.util.StringUtils;
import org.springframework.validation.BindException;
import org.springframework.validation.BindingResult;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.NoHandlerFoundException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.util.ArrayList;
import java.util.List;

/**
 * MVC 全局异常处理（03-03 §2.2）：所有异常统一转换为 ApiResult。
 *
 * <p>权限框架在 Filter 层抛出的认证/授权异常不在本类捕获范围，需由
 * {@code AuthenticationEntryPoint} / {@code AccessDeniedHandler} 写同一结构；
 * 业务侧统一抛 {@link BizException} 并携带 40101 / 40301 即可。</p>
 */
@Order(Ordered.HIGHEST_PRECEDENCE)
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(BizException.class)
    public ResponseEntity<ApiResult<Object>> handleBizException(BizException ex) {
        ErrorCode errorCode = ex.errorCode();
        ApiResult<Object> body = ApiResult.fail(errorCode, ex.userMessage(), ex.data());
        String traceId = StringUtils.hasText(ex.traceId()) ? ex.traceId() : TraceContext.traceId();
        return response(body.withContext(traceId, TraceContext.timestamp()), errorCode.httpStatus());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiResult<Object>> handleMethodArgumentNotValid(MethodArgumentNotValidException ex) {
        return validationFailed(ex.getBindingResult());
    }

    @ExceptionHandler(BindException.class)
    public ResponseEntity<ApiResult<Object>> handleBindException(BindException ex) {
        return validationFailed(ex.getBindingResult());
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ApiResult<Object>> handleConstraintViolation(ConstraintViolationException ex) {
        List<FieldError> fieldErrors = new ArrayList<>();
        for (ConstraintViolation<?> violation : ex.getConstraintViolations()) {
            String field = violation.getPropertyPath() == null
                    ? "" : violation.getPropertyPath().toString();
            fieldErrors.add(FieldError.of(field, violation.getMessage()));
        }
        return response(ApiResult.validationFailed(fieldErrors), ErrorCodes.PARAM_INVALID.httpStatus());
    }

    @ExceptionHandler({
            HttpMessageNotReadableException.class,
            MissingServletRequestParameterException.class,
            MethodArgumentTypeMismatchException.class,
            HttpRequestMethodNotSupportedException.class
    })
    public ResponseEntity<ApiResult<Object>> handleBadRequest(Exception ex) {
        String message = "请求参数格式错误";
        if (ex instanceof MissingServletRequestParameterException missing) {
            message = "缺少参数 " + missing.getParameterName();
        } else if (ex instanceof MethodArgumentTypeMismatchException mismatch) {
            message = "参数格式错误 " + mismatch.getName();
        }
        return response(ApiResult.fail(ErrorCodes.PARAM_INVALID, message, null),
                ErrorCodes.PARAM_INVALID.httpStatus());
    }

    @ExceptionHandler({NoResourceFoundException.class, NoHandlerFoundException.class})
    public ResponseEntity<ApiResult<Object>> handleNotFound(Exception ex) {
        return response(ApiResult.fail(ErrorCodes.NOT_FOUND), ErrorCodes.NOT_FOUND.httpStatus());
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiResult<Object>> handleException(Exception ex) {
        String traceId = TraceContext.traceId();
        log.error("Unhandled exception, traceId={}", traceId, ex);
        return response(ApiResult.fail(ErrorCodes.INTERNAL_ERROR), ErrorCodes.INTERNAL_ERROR.httpStatus());
    }

    private ResponseEntity<ApiResult<Object>> validationFailed(BindingResult bindingResult) {
        List<FieldError> fieldErrors = new ArrayList<>();
        for (org.springframework.validation.FieldError error : bindingResult.getFieldErrors()) {
            fieldErrors.add(FieldError.of(error.getField(), error.getDefaultMessage()));
        }
        return response(ApiResult.validationFailed(fieldErrors), ErrorCodes.PARAM_INVALID.httpStatus());
    }

    @SuppressWarnings("unchecked")
    private ResponseEntity<ApiResult<Object>> response(ApiResult<?> body, int httpStatus) {
        return ResponseEntity.status(HttpStatusCode.valueOf(httpStatus)).body((ApiResult<Object>) body);
    }
}
