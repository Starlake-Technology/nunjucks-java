package uk.starlake.nunjucks.parser.node;

import java.util.List;

public class FunctionCall extends Expression {

    private final Expression callee;
    private final List<Expression> arguments;

    public FunctionCall(Expression callee, List<Expression> arguments, int line, int column) {
        super(line, column);
        this.callee = callee;
        this.arguments = arguments;
    }

    public Expression getCallee() {
        return callee;
    }

    public List<Expression> getArguments() {
        return arguments;
    }
}
