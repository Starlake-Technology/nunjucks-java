package uk.starlake.nunjucks.parser.node;

public class RawNode extends Node {

    private final String content;

    public RawNode(String content, int line, int column) {
        super(line, column);
        this.content = content;
    }

    public String getContent() {
        return content;
    }
}
