package uk.starlake.nunjucks.parser.node;

public class Literal extends Expression {

    private final Object value;

    public Literal(Object value, int line, int column) {
        super(line, column);
        this.value = value;
    }

    public Object getValue() {
        return value;
    }
}
