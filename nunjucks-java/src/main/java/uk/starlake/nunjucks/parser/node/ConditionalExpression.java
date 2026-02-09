package uk.starlake.nunjucks.parser.node;

public class ConditionalExpression extends Expression {

    private final Expression trueValue;
    private final Expression condition;
    private final Expression falseValue;

    public ConditionalExpression(Expression trueValue, Expression condition, Expression falseValue, int line, int column) {
        super(line, column);
        this.trueValue = trueValue;
        this.condition = condition;
        this.falseValue = falseValue;
    }

    public Expression getTrueValue() {
        return trueValue;
    }

    public Expression getCondition() {
        return condition;
    }

    public Expression getFalseValue() {
        return falseValue;
    }
}
