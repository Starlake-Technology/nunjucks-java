package uk.starlake.nunjucks.parser.node;

import java.util.List;

public class TemplateNode extends Node {

    private final List<Node> body;
    private final ExtendsNode extendsNode;

    public TemplateNode(List<Node> body, ExtendsNode extendsNode, int line, int column) {
        super(line, column);
        this.body = body;
        this.extendsNode = extendsNode;
    }

    public List<Node> getBody() {
        return body;
    }

    public ExtendsNode getExtendsNode() {
        return extendsNode;
    }
}
