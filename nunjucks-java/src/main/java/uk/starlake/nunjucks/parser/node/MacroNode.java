package uk.starlake.nunjucks.parser.node;

import java.util.List;

public class MacroNode extends Node {

    private final String name;
    private final List<MacroArg> args;
    private final List<Node> body;

    public MacroNode(String name, List<MacroArg> args, List<Node> body, int line, int column) {
        super(line, column);
        this.name = name;
        this.args = args;
        this.body = body;
    }

    public String getName() {
        return name;
    }

    public List<MacroArg> getArgs() {
        return args;
    }

    public List<Node> getBody() {
        return body;
    }

    public static class MacroArg {
        private final String name;
        private final Expression defaultValue;

        public MacroArg(String name, Expression defaultValue) {
            this.name = name;
            this.defaultValue = defaultValue;
        }

        public String getName() {
            return name;
        }

        public Expression getDefaultValue() {
            return defaultValue;
        }
    }
}
