package uk.starlake.nunjucks.parser.node;

import java.util.List;

public class ArrayLiteral extends Expression {

    private final List<Expression> elements;

    public ArrayLiteral(List<Expression> elements, int line, int column) {
        super(line, column);
        this.elements = elements;
    }

    public List<Expression> getElements() {
        return elements;
    }
}
