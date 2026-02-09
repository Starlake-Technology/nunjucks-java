package uk.starlake.nunjucks.spring;

import uk.starlake.nunjucks.NunjucksEngine;
import uk.starlake.nunjucks.loader.ClasspathTemplateLoader;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.nio.charset.Charset;

@AutoConfiguration
@ConditionalOnClass(NunjucksEngine.class)
@EnableConfigurationProperties(NunjucksProperties.class)
public class NunjucksAutoConfiguration {

    private final NunjucksProperties properties;

    public NunjucksAutoConfiguration(NunjucksProperties properties) {
        this.properties = properties;
    }

    @Bean
    @ConditionalOnMissingBean
    public NunjucksEngine nunjucksEngine() {
        String prefix = properties.getPrefix();
        if (prefix.startsWith("classpath:")) {
            prefix = prefix.substring("classpath:".length());
        }
        ClasspathTemplateLoader loader = new ClasspathTemplateLoader(
                prefix, Charset.forName(properties.getCharset()));
        return NunjucksEngine.builder()
                .templateLoader(loader)
                .autoescape(properties.isAutoescape())
                .trimBlocks(properties.isTrimBlocks())
                .lstripBlocks(properties.isLstripBlocks())
                .cacheTemplates(properties.isCache())
                .build();
    }

    @Configuration(proxyBeanMethods = false)
    @ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
    static class NunjucksWebMvcConfiguration {

        @Bean
        @ConditionalOnMissingBean
        NunjucksViewResolver nunjucksViewResolver(NunjucksEngine engine, NunjucksProperties properties) {
            NunjucksViewResolver resolver = new NunjucksViewResolver(engine);
            resolver.setPrefix(properties.getPrefix());
            resolver.setSuffix(properties.getSuffix());
            resolver.setCache(properties.isCache());
            resolver.setContentType(properties.getContentType());
            resolver.setOrder(1);
            return resolver;
        }
    }

    @Configuration(proxyBeanMethods = false)
    @ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.REACTIVE)
    static class NunjucksReactiveWebConfiguration {

        @Bean
        @ConditionalOnMissingBean
        NunjucksReactiveViewResolver nunjucksReactiveViewResolver(NunjucksEngine engine, NunjucksProperties properties) {
            NunjucksReactiveViewResolver resolver = new NunjucksReactiveViewResolver(engine);
            resolver.setPrefix(properties.getPrefix());
            resolver.setSuffix(properties.getSuffix());
            return resolver;
        }
    }
}
