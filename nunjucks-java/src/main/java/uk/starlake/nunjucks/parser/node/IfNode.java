package uk.starlake.nunjucks.parser.node;

import java.util.List;

public class IfNode extends Node {

    private final Expression condition;
    private final List<Node> body;
    private final List<ElifBranch> elifBranches;
    private final List<Node> elseBody;

    public IfNode(Expression condition, List<Node> body, List<ElifBranch> elifBranches, List<Node> elseBody, int line, int column) {
        super(line, column);
        this.condition = condition;
        this.body = body;
        this.elifBranches = elifBranches;
        this.elseBody = elseBody;
    }

    public Expression getCondition() {
        return condition;
    }

    public List<Node> getBody() {
        return body;
    }

    public List<ElifBranch> getElifBranches() {
        return elifBranches;
    }

    public List<Node> getElseBody() {
        return elseBody;
    }

    public static class ElifBranch {
        private final Expression condition;
        private final List<Node> body;

        public ElifBranch(Expression condition, List<Node> body) {
            this.condition = condition;
            this.body = body;
        }

        public Expression getCondition() {
            return condition;
        }

        public List<Node> getBody() {
            return body;
        }
    }
}
