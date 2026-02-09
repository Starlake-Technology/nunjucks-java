package uk.starlake.nunjucks.spring;

import uk.starlake.nunjucks.NunjucksEngine;
import org.springframework.web.reactive.result.view.AbstractUrlBasedView;
import org.springframework.web.reactive.result.view.UrlBasedViewResolver;

public class NunjucksReactiveViewResolver extends UrlBasedViewResolver {

    private final NunjucksEngine engine;

    public NunjucksReactiveViewResolver(NunjucksEngine engine) {
        this.engine = engine;
        setViewClass(NunjucksReactiveView.class);
    }

    @Override
    protected Class<?> requiredViewClass() {
        return NunjucksReactiveView.class;
    }

    @Override
    protected AbstractUrlBasedView createView(String viewName) {
        NunjucksReactiveView view = (NunjucksReactiveView) super.createView(viewName);
        if (view != null) {
            view.setEngine(engine);
        }
        return view;
    }
}
