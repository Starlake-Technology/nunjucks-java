package uk.starlake.nunjucks.parser.node;

import java.util.List;

public class SetNode extends Node {

    private final String name;
    private final Expression value;
    private final List<Node> body;

    public SetNode(String name, Expression value, List<Node> body, int line, int column) {
        super(line, column);
        this.name = name;
        this.value = value;
        this.body = body;
    }

    public String getName() {
        return name;
    }

    public Expression getValue() {
        return value;
    }

    public List<Node> getBody() {
        return body;
    }

    public boolean isBlock() {
        return body != null && !body.isEmpty();
    }
}
