package uk.starlake.nunjucks.parser.node;

public class MemberAccess extends Expression {

    private final Expression object;
    private final Expression property;
    private final boolean computed; // true for foo["bar"], false for foo.bar

    public MemberAccess(Expression object, Expression property, boolean computed, int line, int column) {
        super(line, column);
        this.object = object;
        this.property = property;
        this.computed = computed;
    }

    public Expression getObject() {
        return object;
    }

    public Expression getProperty() {
        return property;
    }

    public boolean isComputed() {
        return computed;
    }
}
