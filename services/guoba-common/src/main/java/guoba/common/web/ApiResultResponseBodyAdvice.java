package guoba.common.web;

import guoba.common.context.TraceContext;
import guoba.common.response.ApiResult;
import org.springframework.core.MethodParameter;
import org.springframework.http.MediaType;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.http.converter.HttpMessageConverter;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.mvc.method.annotation.ResponseBodyAdvice;

/**
 * 兜底回填 traceId / timestamp：业务代码手动 new ApiResult 时也能保证五字段齐备。
 * 只对 ApiResult 生效，不改其他返回体（actuator / 文件下载等保持原样）。
 */
@RestControllerAdvice
public class ApiResultResponseBodyAdvice implements ResponseBodyAdvice<Object> {

    @Override
    public boolean supports(MethodParameter returnType, Class<? extends HttpMessageConverter<?>> converterType) {
        return true;
    }

    @Override
    public Object beforeBodyWrite(Object body, MethodParameter returnType, MediaType selectedContentType,
                                  Class<? extends HttpMessageConverter<?>> selectedConverterType,
                                  ServerHttpRequest request, ServerHttpResponse response) {
        if (body instanceof ApiResult<?> result
                && (!StringUtils.hasText(result.traceId()) || !StringUtils.hasText(result.timestamp()))) {
            return result.withContext(TraceContext.traceId(), TraceContext.timestamp());
        }
        return body;
    }
}
