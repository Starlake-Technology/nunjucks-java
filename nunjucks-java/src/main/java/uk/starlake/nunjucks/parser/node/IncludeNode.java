package uk.starlake.nunjucks.parser.node;

public class IncludeNode extends Node {

    private final String templateName;
    private final boolean ignoreMissing;

    public IncludeNode(String templateName, boolean ignoreMissing, int line, int column) {
        super(line, column);
        this.templateName = templateName;
        this.ignoreMissing = ignoreMissing;
    }

    public String getTemplateName() {
        return templateName;
    }

    public boolean isIgnoreMissing() {
        return ignoreMissing;
    }
}
