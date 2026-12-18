package guoba.common.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import feign.codec.ErrorDecoder;
import guoba.common.feign.FeignErrorDecoder;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.AutoConfigureBefore;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;

/** Feign 错误解码自动装配；业务服务自定义 ErrorDecoder 时自动让位。 */
@AutoConfiguration
@AutoConfigureBefore(name = "org.springframework.cloud.openfeign.FeignAutoConfiguration")
@ConditionalOnClass({ErrorDecoder.class, ObjectMapper.class})
public class GuobaFeignAutoConfiguration {

    @Bean
    @ConditionalOnMissingBean(ErrorDecoder.class)
    public ErrorDecoder feignErrorDecoder(ObjectProvider<ObjectMapper> objectMapperProvider) {
        return new FeignErrorDecoder(objectMapperProvider.getIfAvailable(ObjectMapper::new));
    }
}
