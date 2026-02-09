package uk.starlake.nunjucks.loader;

import uk.starlake.nunjucks.exception.TemplateNotFoundException;

public interface TemplateLoader {
    String load(String name) throws TemplateNotFoundException;
}
