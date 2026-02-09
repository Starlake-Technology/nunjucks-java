package uk.starlake.nunjucks.exception;

public class TemplateNotFoundException extends NunjucksException {

    public TemplateNotFoundException(String templateName) {
        super("Template not found: " + templateName);
    }
}
