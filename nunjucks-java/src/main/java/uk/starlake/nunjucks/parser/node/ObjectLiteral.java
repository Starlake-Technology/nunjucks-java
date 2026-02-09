package uk.starlake.nunjucks.parser.node;

import java.util.List;

public class ObjectLiteral extends Expression {

    private final List<Expression> keys;
    private final List<Expression> values;

    public ObjectLiteral(List<Expression> keys, List<Expression> values, int line, int column) {
        super(line, column);
        this.keys = keys;
        this.values = values;
    }

    public List<Expression> getKeys() {
        return keys;
    }

    public List<Expression> getValues() {
        return values;
    }
}
