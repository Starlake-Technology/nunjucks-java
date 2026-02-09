package uk.starlake.nunjucks.parser.node;

public class TextNode extends Node {

    private final String text;

    public TextNode(String text, int line, int column) {
        super(line, column);
        this.text = text;
    }

    public String getText() {
        return text;
    }
}
