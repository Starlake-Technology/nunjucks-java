package uk.starlake.nunjucks.exception;

public class TemplateSyntaxException extends NunjucksException {

    public TemplateSyntaxException(String message, String templateName, int line, int column) {
        super(message, templateName, line, column);
    }

    public TemplateSyntaxException(String message, int line, int column) {
        super(message, null, line, column);
    }
}
