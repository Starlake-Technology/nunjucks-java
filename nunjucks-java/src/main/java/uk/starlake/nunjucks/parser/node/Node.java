package uk.starlake.nunjucks.parser.node;

public abstract class Node {

    private final int line;
    private final int column;

    protected Node(int line, int column) {
        this.line = line;
        this.column = column;
    }

    public int getLine() {
        return line;
    }

    public int getColumn() {
        return column;
    }
}
