package guoba.common.config;

import com.baomidou.mybatisplus.core.handlers.MetaObjectHandler;
import com.baomidou.mybatisplus.extension.plugins.MybatisPlusInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.OptimisticLockerInnerInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.PaginationInnerInterceptor;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class GuobaMybatisPlusAutoConfigurationTest {

    private final ApplicationContextRunner runner = new ApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(GuobaMybatisPlusAutoConfiguration.class));

    @Test
    void registersInterceptorAndMetaObjectHandler() {
        runner.run(context -> {
            MybatisPlusInterceptor interceptor = context.getBean(MybatisPlusInterceptor.class);
            assertEquals(2, interceptor.getInterceptors().size());
            assertInstanceOf(OptimisticLockerInnerInterceptor.class, interceptor.getInterceptors().get(0));
            assertInstanceOf(PaginationInnerInterceptor.class, interceptor.getInterceptors().get(1));
            assertNotNull(context.getBean(MetaObjectHandler.class));
        });
    }

    @Test
    void backsOffWhenServiceDefinesItsOwnBeans() {
        runner.withUserConfiguration(CustomConfig.class).run(context -> {
            assertEquals(1, context.getBeanNamesForType(MybatisPlusInterceptor.class).length);
            assertInstanceOf(CustomInterceptor.class, context.getBean(MybatisPlusInterceptor.class));
        });
    }

    @Configuration(proxyBeanMethods = false)
    static class CustomConfig {
        @Bean
        MybatisPlusInterceptor customInterceptor() {
            return new CustomInterceptor();
        }
    }

    static class CustomInterceptor extends MybatisPlusInterceptor {
    }
}
