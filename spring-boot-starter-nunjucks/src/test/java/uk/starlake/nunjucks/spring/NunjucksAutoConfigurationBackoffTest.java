package uk.starlake.nunjucks.spring;

import uk.starlake.nunjucks.NunjucksEngine;
import uk.starlake.nunjucks.loader.ClasspathTemplateLoader;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.runner.WebApplicationContextRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import static org.assertj.core.api.Assertions.assertThat;

class NunjucksAutoConfigurationBackoffTest {

    private final WebApplicationContextRunner contextRunner = new WebApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(NunjucksAutoConfiguration.class));

    @Test
    void defaultConfiguration() {
        contextRunner.run(context -> {
            assertThat(context).hasSingleBean(NunjucksEngine.class);
            assertThat(context).hasSingleBean(NunjucksViewResolver.class);
        });
    }

    @Test
    void backsOffWhenCustomEngineBeanDefined() {
        contextRunner.withUserConfiguration(CustomEngineConfig.class)
                .run(context -> {
                    assertThat(context).hasSingleBean(NunjucksEngine.class);
                    NunjucksEngine engine = context.getBean(NunjucksEngine.class);
                    assertThat(engine.isAutoescape()).isFalse();
                });
    }

    @Test
    void propertiesApplied() {
        contextRunner
                .withPropertyValues(
                        "spring.nunjucks.autoescape=false",
                        "spring.nunjucks.suffix=.html",
                        "spring.nunjucks.trim-blocks=true"
                )
                .run(context -> {
                    NunjucksEngine engine = context.getBean(NunjucksEngine.class);
                    assertThat(engine.isAutoescape()).isFalse();
                    assertThat(engine.isTrimBlocks()).isTrue();
                });
    }

    @Configuration(proxyBeanMethods = false)
    static class CustomEngineConfig {
        @Bean
        NunjucksEngine nunjucksEngine() {
            return NunjucksEngine.builder()
                    .templateLoader(new ClasspathTemplateLoader("/templates/"))
                    .autoescape(false)
                    .build();
        }
    }
}
