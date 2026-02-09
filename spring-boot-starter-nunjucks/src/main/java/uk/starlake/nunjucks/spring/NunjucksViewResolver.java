package uk.starlake.nunjucks.spring;

import uk.starlake.nunjucks.NunjucksEngine;
import org.springframework.web.servlet.view.AbstractTemplateViewResolver;
import org.springframework.web.servlet.view.AbstractUrlBasedView;

public class NunjucksViewResolver extends AbstractTemplateViewResolver {

    private final NunjucksEngine engine;

    public NunjucksViewResolver(NunjucksEngine engine) {
        this.engine = engine;
        setViewClass(NunjucksView.class);
    }

    @Override
    protected Class<?> requiredViewClass() {
        return NunjucksView.class;
    }

    @Override
    protected AbstractUrlBasedView instantiateView() {
        NunjucksView view = new NunjucksView();
        view.setEngine(engine);
        return view;
    }
}
