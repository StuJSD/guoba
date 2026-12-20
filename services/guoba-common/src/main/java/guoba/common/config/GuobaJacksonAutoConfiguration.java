package guoba.common.config;

import guoba.common.jackson.GuobaFormatModule;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.jackson.autoconfigure.JsonMapperBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import tools.jackson.databind.json.JsonMapper;

import java.text.SimpleDateFormat;
import java.util.TimeZone;

/** JSON 全局格式自动装配（03-03 §2.7），Boot 4 默认使用 Jackson 3 的 JsonMapper。 */
@AutoConfiguration
@ConditionalOnClass(JsonMapper.class)
public class GuobaJacksonAutoConfiguration {

    @Bean
    @ConditionalOnMissingBean(name = "guobaJsonMapperBuilderCustomizer")
    public JsonMapperBuilderCustomizer guobaJsonMapperBuilderCustomizer() {
        return builder -> builder
                .defaultDateFormat(new SimpleDateFormat(GuobaFormatModule.DATE_TIME_PATTERN))
                .defaultTimeZone(TimeZone.getTimeZone(GuobaFormatModule.ZONE))
                .addModule(new GuobaFormatModule());
    }
}
