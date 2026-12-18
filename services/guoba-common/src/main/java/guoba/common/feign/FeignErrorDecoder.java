package guoba.common.feign;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import feign.Response;
import feign.Util;
import feign.codec.ErrorDecoder;
import guoba.common.exception.BizException;
import guoba.common.exception.ErrorCode;
import guoba.common.exception.ErrorCodes;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.util.StringUtils;

import java.io.IOException;
import java.io.InputStream;

/**
 * Feign 错误解码（03-10 §错误映射）：下游 {code,message,data,traceId,timestamp} 还原为 BizException。
 *
 * <p>业务异常（code != 0）不走 fallback；40301 原样透传，50001 保留下游 traceId。</p>
 */
public class FeignErrorDecoder implements ErrorDecoder {

    private static final Logger log = LoggerFactory.getLogger(FeignErrorDecoder.class);

    private final ObjectMapper objectMapper;
    private final ErrorDecoder fallback = new Default();

    public FeignErrorDecoder(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @Override
    public Exception decode(String methodKey, Response response) {
        byte[] body = readBody(methodKey, response);
        if (body != null && body.length > 0) {
            try {
                JsonNode node = objectMapper.readTree(body);
                if (node != null && node.isObject() && node.hasNonNull("code")) {
                    int code = node.get("code").asInt();
                    if (code != 0) {
                        String message = node.path("message").asText("");
                        String traceId = node.path("traceId").asText("");
                        Object data = node.hasNonNull("data")
                                ? objectMapper.convertValue(node.get("data"), Object.class) : null;
                        ErrorCode errorCode = ErrorCodes.infer(code, message);
                        BizException exception = new BizException(errorCode, message, data, null);
                        if (StringUtils.hasText(traceId)) {
                            exception.withTraceId(traceId);
                        }
                        return exception;
                    }
                }
            } catch (IOException ex) {
                log.warn("Decode feign error envelope failed, methodKey={}, status={}", methodKey, response.status(), ex);
            }
        }
        return fallback.decode(methodKey, response);
    }

    private byte[] readBody(String methodKey, Response response) {
        if (response.body() == null) {
            return null;
        }
        try (InputStream inputStream = response.body().asInputStream()) {
            return Util.toByteArray(inputStream);
        } catch (IOException ex) {
            log.warn("Read feign error body failed, methodKey={}", methodKey, ex);
            return null;
        }
    }
}
