package uk.starlake.nunjucks.parser.node;

import java.util.List;

public class BlockNode extends Node {

    private final String name;
    private final List<Node> body;

    public BlockNode(String name, List<Node> body, int line, int column) {
        super(line, column);
        this.name = name;
        this.body = body;
    }

    public String getName() {
        return name;
    }

    public List<Node> getBody() {
        return body;
    }
}
