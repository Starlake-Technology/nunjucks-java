package uk.starlake.nunjucks.spring;

import uk.starlake.nunjucks.NunjucksEngine;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.core.io.buffer.DataBufferFactory;
import org.springframework.http.MediaType;
import org.springframework.web.reactive.result.view.AbstractUrlBasedView;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.nio.charset.StandardCharsets;
import java.util.Map;

public class NunjucksReactiveView extends AbstractUrlBasedView {

    private NunjucksEngine engine;

    public void setEngine(NunjucksEngine engine) {
        this.engine = engine;
    }

    @Override
    public boolean checkResourceExists(java.util.Locale locale) throws Exception {
        try {
            String templateName = getUrl();
            if (templateName != null) {
                if (templateName.startsWith("classpath:/templates/")) {
                    templateName = templateName.substring("classpath:/templates/".length());
                }
                if (templateName.startsWith("/templates/")) {
                    templateName = templateName.substring("/templates/".length());
                }
            }
            engine.getTemplate(templateName);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    @Override
    protected Mono<Void> renderInternal(Map<String, Object> model, MediaType contentType,
                                         ServerWebExchange exchange) {
        String templateName = getUrl();
        if (templateName != null) {
            if (templateName.startsWith("classpath:/templates/")) {
                templateName = templateName.substring("classpath:/templates/".length());
            }
            if (templateName.startsWith("/templates/")) {
                templateName = templateName.substring("/templates/".length());
            }
        }
        String result = engine.render(templateName, model);
        DataBufferFactory bufferFactory = exchange.getResponse().bufferFactory();
        DataBuffer buffer = bufferFactory.wrap(result.getBytes(StandardCharsets.UTF_8));
        return exchange.getResponse().writeWith(Flux.just(buffer));
    }
}
