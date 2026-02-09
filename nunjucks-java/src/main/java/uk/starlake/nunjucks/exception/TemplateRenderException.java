package uk.starlake.nunjucks.exception;

public class TemplateRenderException extends NunjucksException {

    public TemplateRenderException(String message) {
        super(message);
    }

    public TemplateRenderException(String message, String templateName, int line, int column) {
        super(message, templateName, line, column);
    }

    public TemplateRenderException(String message, Throwable cause) {
        super(message, cause);
    }
}
