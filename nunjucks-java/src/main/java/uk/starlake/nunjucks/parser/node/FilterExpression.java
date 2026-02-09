package uk.starlake.nunjucks.parser.node;

import java.util.List;

public class FilterExpression extends Expression {

    private final Expression target;
    private final String filterName;
    private final List<Expression> arguments;

    public FilterExpression(Expression target, String filterName, List<Expression> arguments, int line, int column) {
        super(line, column);
        this.target = target;
        this.filterName = filterName;
        this.arguments = arguments;
    }

    public Expression getTarget() {
        return target;
    }

    public String getFilterName() {
        return filterName;
    }

    public List<Expression> getArguments() {
        return arguments;
    }
}
