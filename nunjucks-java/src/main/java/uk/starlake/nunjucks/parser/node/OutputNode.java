package uk.starlake.nunjucks.parser.node;

public class OutputNode extends Node {

    private final Expression expression;

    public OutputNode(Expression expression, int line, int column) {
        super(line, column);
        this.expression = expression;
    }

    public Expression getExpression() {
        return expression;
    }
}
