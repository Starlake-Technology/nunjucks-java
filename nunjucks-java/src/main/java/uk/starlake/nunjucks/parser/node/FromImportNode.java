package uk.starlake.nunjucks.parser.node;

import java.util.Map;

public class FromImportNode extends Node {

    private final String templateName;
    private final Map<String, String> imports;

    public FromImportNode(String templateName, Map<String, String> imports, int line, int column) {
        super(line, column);
        this.templateName = templateName;
        this.imports = imports;
    }

    public String getTemplateName() {
        return templateName;
    }

    public Map<String, String> getImports() {
        return imports;
    }
}
