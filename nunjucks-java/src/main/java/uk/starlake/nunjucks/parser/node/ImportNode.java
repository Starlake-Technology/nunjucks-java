package uk.starlake.nunjucks.parser.node;

public class ImportNode extends Node {

    private final String templateName;
    private final String alias;

    public ImportNode(String templateName, String alias, int line, int column) {
        super(line, column);
        this.templateName = templateName;
        this.alias = alias;
    }

    public String getTemplateName() {
        return templateName;
    }

    public String getAlias() {
        return alias;
    }
}
