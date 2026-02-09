package uk.starlake.nunjucks.exception;

public class NunjucksException extends RuntimeException {

    private final String templateName;
    private final int line;
    private final int column;

    public NunjucksException(String message) {
        this(message, null, -1, -1);
    }

    public NunjucksException(String message, String templateName, int line, int column) {
        super(formatMessage(message, templateName, line, column));
        this.templateName = templateName;
        this.line = line;
        this.column = column;
    }

    public NunjucksException(String message, Throwable cause) {
        super(message, cause);
        this.templateName = null;
        this.line = -1;
        this.column = -1;
    }

    public String getTemplateName() {
        return templateName;
    }

    public int getLine() {
        return line;
    }

    public int getColumn() {
        return column;
    }

    private static String formatMessage(String message, String templateName, int line, int column) {
        if (templateName != null && line >= 0) {
            return String.format("%s (%s, line %d, col %d)", message, templateName, line, column);
        } else if (line >= 0) {
            return String.format("%s (line %d, col %d)", message, line, column);
        }
        return message;
    }
}
