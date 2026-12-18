package guoba.common.config;

import guoba.common.web.AccessLogFilter;
import guoba.common.web.ApiResultResponseBodyAdvice;
import guoba.common.web.GlobalExceptionHandler;
import guoba.common.web.TraceContextFilter;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.DispatcherServlet;

/** MVC 统一返回/异常处理的自动装配，使用方引入 guoba-common 且具备 MVC 环境即生效。 */
@AutoConfiguration
@ConditionalOnClass({DispatcherServlet.class, RestControllerAdvice.class})
public class GuobaWebMvcAutoConfiguration {

    @Bean
    @ConditionalOnMissingBean
    public TraceContextFilter traceContextFilter() {
        return new TraceContextFilter();
    }

    /** 默认开启，设 guoba.access-log.enabled=false 可关闭。 */
    @Bean
    @ConditionalOnProperty(prefix = "guoba.access-log", name = "enabled", havingValue = "true", matchIfMissing = true)
    @ConditionalOnMissingBean
    public AccessLogFilter accessLogFilter() {
        return new AccessLogFilter();
    }

    @Bean
    @ConditionalOnMissingBean
    public GlobalExceptionHandler globalExceptionHandler() {
        return new GlobalExceptionHandler();
    }

    @Bean
    @ConditionalOnMissingBean
    public ApiResultResponseBodyAdvice apiResultResponseBodyAdvice() {
        return new ApiResultResponseBodyAdvice();
    }
}
