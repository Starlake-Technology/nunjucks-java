package uk.starlake.nunjucks.parser.node;

import java.util.List;

public class CallNode extends Node {

    private final Expression callee;
    private final List<Expression> arguments;
    private final List<String> callerArgs;
    private final List<Node> body;

    public CallNode(Expression callee, List<Expression> arguments, List<String> callerArgs, List<Node> body, int line, int column) {
        super(line, column);
        this.callee = callee;
        this.arguments = arguments;
        this.callerArgs = callerArgs;
        this.body = body;
    }

    public Expression getCallee() {
        return callee;
    }

    public List<Expression> getArguments() {
        return arguments;
    }

    public List<String> getCallerArgs() {
        return callerArgs;
    }

    public List<Node> getBody() {
        return body;
    }
}
