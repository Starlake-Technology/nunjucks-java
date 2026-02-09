package uk.starlake.nunjucks.parser.node;

public class ExtendsNode extends Node {

    private final String templateName;

    public ExtendsNode(String templateName, int line, int column) {
        super(line, column);
        this.templateName = templateName;
    }

    public String getTemplateName() {
        return templateName;
    }
}
