package uk.starlake.nunjucks.parser.node;

import java.util.List;

public class FilterBlockNode extends Node {

    private final String filterName;
    private final List<Expression> arguments;
    private final List<Node> body;

    public FilterBlockNode(String filterName, List<Expression> arguments, List<Node> body, int line, int column) {
        super(line, column);
        this.filterName = filterName;
        this.arguments = arguments;
        this.body = body;
    }

    public String getFilterName() {
        return filterName;
    }

    public List<Expression> getArguments() {
        return arguments;
    }

    public List<Node> getBody() {
        return body;
    }
}
