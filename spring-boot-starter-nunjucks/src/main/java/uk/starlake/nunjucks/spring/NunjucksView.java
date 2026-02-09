package uk.starlake.nunjucks.spring;

import uk.starlake.nunjucks.NunjucksEngine;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.servlet.view.AbstractTemplateView;

import java.io.PrintWriter;
import java.util.Map;

public class NunjucksView extends AbstractTemplateView {

    private NunjucksEngine engine;

    public void setEngine(NunjucksEngine engine) {
        this.engine = engine;
    }

    @Override
    protected void renderMergedTemplateModel(Map<String, Object> model,
                                              HttpServletRequest request,
                                              HttpServletResponse response) throws Exception {
        String templateName = getUrl();
        if (templateName != null) {
            // Strip the prefix that the view resolver added — the engine loader handles it
            String prefix = "classpath:/templates/";
            if (templateName.startsWith(prefix)) {
                templateName = templateName.substring(prefix.length());
            }
            // Also handle /templates/ prefix
            if (templateName.startsWith("/templates/")) {
                templateName = templateName.substring("/templates/".length());
            }
        }
        String result = engine.render(templateName, model);
        response.setContentType(getContentType());
        PrintWriter writer = response.getWriter();
        writer.write(result);
        writer.flush();
    }
}
