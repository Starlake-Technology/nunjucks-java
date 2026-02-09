package uk.starlake.nunjucks.parser.node;

import java.util.List;

public class ForNode extends Node {

    private final String valueName;
    private final String keyName;
    private final Expression iterable;
    private final List<Node> body;
    private final List<Node> elseBody;

    public ForNode(String valueName, String keyName, Expression iterable, List<Node> body, List<Node> elseBody, int line, int column) {
        super(line, column);
        this.valueName = valueName;
        this.keyName = keyName;
        this.iterable = iterable;
        this.body = body;
        this.elseBody = elseBody;
    }

    public String getValueName() {
        return valueName;
    }

    public String getKeyName() {
        return keyName;
    }

    public Expression getIterable() {
        return iterable;
    }

    public List<Node> getBody() {
        return body;
    }

    public List<Node> getElseBody() {
        return elseBody;
    }
}
