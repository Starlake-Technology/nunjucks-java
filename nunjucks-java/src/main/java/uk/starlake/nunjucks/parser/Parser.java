package uk.starlake.nunjucks.parser;

import uk.starlake.nunjucks.exception.TemplateSyntaxException;
import uk.starlake.nunjucks.lexer.Token;
import uk.starlake.nunjucks.lexer.TokenType;
import uk.starlake.nunjucks.parser.node.*;

import java.util.*;

public class Parser {

    private final List<Token> tokens;
    private final String templateName;
    private int pos;

    public Parser(List<Token> tokens, String templateName) {
        this.tokens = tokens;
        this.templateName = templateName;
        this.pos = 0;
    }

    public Parser(List<Token> tokens) {
        this(tokens, null);
    }

    public TemplateNode parse() {
        List<Node> body = new ArrayList<>();
        ExtendsNode extendsNode = null;

        while (!check(TokenType.EOF)) {
            if (check(TokenType.TEXT)) {
                Token t = advance();
                body.add(new TextNode(t.getValue(), t.getLine(), t.getColumn()));
            } else if (check(TokenType.VARIABLE_START)) {
                body.add(parseOutput());
            } else if (check(TokenType.BLOCK_START)) {
                Node node = parseBlock();
                if (node instanceof ExtendsNode) {
                    extendsNode = (ExtendsNode) node;
                } else {
                    body.add(node);
                }
            } else {
                advance(); // skip unexpected tokens
            }
        }

        return new TemplateNode(body, extendsNode, 1, 1);
    }

    private OutputNode parseOutput() {
        Token start = expect(TokenType.VARIABLE_START);
        Expression expr = parseExpression();
        expect(TokenType.VARIABLE_END);
        return new OutputNode(expr, start.getLine(), start.getColumn());
    }

    private Node parseBlock() {
        Token start = expect(TokenType.BLOCK_START);
        Token tag = expect(TokenType.SYMBOL);
        String tagName = tag.getValue();

        Node result;
        switch (tagName) {
            case "if":
                result = parseIf(start);
                break;
            case "for":
                result = parseFor(start);
                break;
            case "block":
                result = parseBlockDef(start);
                break;
            case "extends":
                result = parseExtends(start);
                break;
            case "include":
                result = parseInclude(start);
                break;
            case "set":
                result = parseSet(start);
                break;
            case "macro":
                result = parseMacro(start);
                break;
            case "call":
                result = parseCall(start);
                break;
            case "filter":
                result = parseFilterBlock(start);
                break;
            case "raw":
            case "verbatim":
                result = parseRaw(start, tagName);
                break;
            case "import":
                result = parseImport(start);
                break;
            case "from":
                result = parseFromImport(start);
                break;
            default:
                throw new TemplateSyntaxException(
                        "Unknown tag: " + tagName, templateName, tag.getLine(), tag.getColumn());
        }
        return result;
    }

    private IfNode parseIf(Token start) {
        Expression condition = parseExpression();
        expect(TokenType.BLOCK_END);

        List<Node> body = parseBody("endif", "elif", "else");
        List<IfNode.ElifBranch> elifBranches = new ArrayList<>();
        List<Node> elseBody = Collections.emptyList();

        while (checkBlockTag("elif")) {
            expect(TokenType.BLOCK_START);
            expect(TokenType.SYMBOL); // "elif"
            Expression elifCondition = parseExpression();
            expect(TokenType.BLOCK_END);
            List<Node> elifBody = parseBody("endif", "elif", "else");
            elifBranches.add(new IfNode.ElifBranch(elifCondition, elifBody));
        }

        if (checkBlockTag("else")) {
            expect(TokenType.BLOCK_START);
            expect(TokenType.SYMBOL); // "else"
            expect(TokenType.BLOCK_END);
            elseBody = parseBody("endif");
        }

        expectBlockTag("endif");
        return new IfNode(condition, body, elifBranches, elseBody, start.getLine(), start.getColumn());
    }

    private ForNode parseFor(Token start) {
        Token valueName = expect(TokenType.SYMBOL);
        String keyName = null;

        if (check(TokenType.COMMA)) {
            advance(); // skip comma
            Token val = expect(TokenType.SYMBOL);
            keyName = valueName.getValue();
            // In Nunjucks: {% for key, value in obj %} — keyName first, then valueName
            // We swap: keyName = first, valueName = second
            String tempKeyName = keyName;
            keyName = tempKeyName;
            // valueName is val
            expect(TokenType.OPERATOR, "in");
            Expression iterable = parseExpression();
            expect(TokenType.BLOCK_END);

            List<Node> body = parseBody("endfor", "else");
            List<Node> elseBody = Collections.emptyList();

            if (checkBlockTag("else")) {
                expect(TokenType.BLOCK_START);
                expect(TokenType.SYMBOL);
                expect(TokenType.BLOCK_END);
                elseBody = parseBody("endfor");
            }
            expectBlockTag("endfor");

            return new ForNode(val.getValue(), keyName, iterable, body, elseBody, start.getLine(), start.getColumn());
        }

        expect(TokenType.OPERATOR, "in");
        Expression iterable = parseExpression();
        expect(TokenType.BLOCK_END);

        List<Node> body = parseBody("endfor", "else");
        List<Node> elseBody = Collections.emptyList();

        if (checkBlockTag("else")) {
            expect(TokenType.BLOCK_START);
            expect(TokenType.SYMBOL);
            expect(TokenType.BLOCK_END);
            elseBody = parseBody("endfor");
        }
        expectBlockTag("endfor");

        return new ForNode(valueName.getValue(), keyName, iterable, body, elseBody, start.getLine(), start.getColumn());
    }

    private BlockNode parseBlockDef(Token start) {
        Token name = expect(TokenType.SYMBOL);
        expect(TokenType.BLOCK_END);
        List<Node> body = parseBody("endblock");
        expectBlockTag("endblock");
        // optional block name after endblock
        if (check(TokenType.SYMBOL)) {
            advance();
        }
        return new BlockNode(name.getValue(), body, start.getLine(), start.getColumn());
    }

    private ExtendsNode parseExtends(Token start) {
        Token name = expect(TokenType.STRING);
        expect(TokenType.BLOCK_END);
        return new ExtendsNode(name.getValue(), start.getLine(), start.getColumn());
    }

    private IncludeNode parseInclude(Token start) {
        Token name = expect(TokenType.STRING);
        boolean ignoreMissing = false;
        if (check(TokenType.SYMBOL) && current().getValue().equals("ignore")) {
            advance();
            if (check(TokenType.SYMBOL) && current().getValue().equals("missing")) {
                advance();
                ignoreMissing = true;
            }
        }
        expect(TokenType.BLOCK_END);
        return new IncludeNode(name.getValue(), ignoreMissing, start.getLine(), start.getColumn());
    }

    private SetNode parseSet(Token start) {
        Token name = expect(TokenType.SYMBOL);
        if (check(TokenType.ASSIGN)) {
            advance(); // skip =
            Expression value = parseExpression();
            expect(TokenType.BLOCK_END);
            return new SetNode(name.getValue(), value, null, start.getLine(), start.getColumn());
        }
        // Block set: {% set x %}content{% endset %}
        expect(TokenType.BLOCK_END);
        List<Node> body = parseBody("endset");
        expectBlockTag("endset");
        return new SetNode(name.getValue(), null, body, start.getLine(), start.getColumn());
    }

    private MacroNode parseMacro(Token start) {
        Token name = expect(TokenType.SYMBOL);
        expect(TokenType.LPAREN);
        List<MacroNode.MacroArg> args = new ArrayList<>();
        while (!check(TokenType.RPAREN)) {
            Token argName = expect(TokenType.SYMBOL);
            Expression defaultValue = null;
            if (check(TokenType.ASSIGN)) {
                advance();
                defaultValue = parseExpression();
            }
            args.add(new MacroNode.MacroArg(argName.getValue(), defaultValue));
            if (!check(TokenType.RPAREN)) {
                expect(TokenType.COMMA);
            }
        }
        expect(TokenType.RPAREN);
        expect(TokenType.BLOCK_END);
        List<Node> body = parseBody("endmacro");
        expectBlockTag("endmacro");
        return new MacroNode(name.getValue(), args, body, start.getLine(), start.getColumn());
    }

    private CallNode parseCall(Token start) {
        List<String> callerArgs = new ArrayList<>();
        if (check(TokenType.LPAREN)) {
            advance();
            while (!check(TokenType.RPAREN)) {
                callerArgs.add(expect(TokenType.SYMBOL).getValue());
                if (!check(TokenType.RPAREN)) {
                    expect(TokenType.COMMA);
                }
            }
            advance(); // skip )
        }
        Expression callee = parsePrimary();
        List<Expression> arguments = new ArrayList<>();
        if (check(TokenType.LPAREN)) {
            advance();
            while (!check(TokenType.RPAREN)) {
                arguments.add(parseExpression());
                if (!check(TokenType.RPAREN)) {
                    expect(TokenType.COMMA);
                }
            }
            advance();
        }
        expect(TokenType.BLOCK_END);
        List<Node> body = parseBody("endcall");
        expectBlockTag("endcall");
        return new CallNode(callee, arguments, callerArgs, body, start.getLine(), start.getColumn());
    }

    private FilterBlockNode parseFilterBlock(Token start) {
        Token filterName = expect(TokenType.SYMBOL);
        List<Expression> arguments = new ArrayList<>();
        if (check(TokenType.LPAREN)) {
            advance();
            while (!check(TokenType.RPAREN)) {
                arguments.add(parseExpression());
                if (!check(TokenType.RPAREN)) {
                    expect(TokenType.COMMA);
                }
            }
            advance();
        }
        expect(TokenType.BLOCK_END);
        List<Node> body = parseBody("endfilter");
        expectBlockTag("endfilter");
        return new FilterBlockNode(filterName.getValue(), arguments, body, start.getLine(), start.getColumn());
    }

    private RawNode parseRaw(Token start, String tagName) {
        expect(TokenType.BLOCK_END);
        String endTag = tagName.equals("raw") ? "endraw" : "endverbatim";
        StringBuilder content = new StringBuilder();

        // Manually scan for the end tag in remaining tokens
        while (!check(TokenType.EOF)) {
            if (checkBlockTag(endTag)) {
                break;
            }
            if (check(TokenType.TEXT)) {
                content.append(current().getValue());
                advance();
            } else if (check(TokenType.VARIABLE_START)) {
                content.append("{{");
                advance();
                while (!check(TokenType.VARIABLE_END) && !check(TokenType.EOF)) {
                    content.append(current().getValue());
                    advance();
                }
                if (check(TokenType.VARIABLE_END)) {
                    content.append("}}");
                    advance();
                }
            } else if (check(TokenType.BLOCK_START)) {
                content.append("{%");
                advance();
                while (!check(TokenType.BLOCK_END) && !check(TokenType.EOF)) {
                    content.append(current().getValue());
                    advance();
                }
                if (check(TokenType.BLOCK_END)) {
                    content.append("%}");
                    advance();
                }
            } else {
                advance();
            }
        }

        expectBlockTag(endTag);
        return new RawNode(content.toString(), start.getLine(), start.getColumn());
    }

    private ImportNode parseImport(Token start) {
        Token templateName = expect(TokenType.STRING);
        expect(TokenType.SYMBOL, "as");
        Token alias = expect(TokenType.SYMBOL);
        expect(TokenType.BLOCK_END);
        return new ImportNode(templateName.getValue(), alias.getValue(), start.getLine(), start.getColumn());
    }

    private FromImportNode parseFromImport(Token start) {
        Token templateName = expect(TokenType.STRING);
        expect(TokenType.SYMBOL, "import");
        Map<String, String> imports = new LinkedHashMap<>();
        do {
            Token name = expect(TokenType.SYMBOL);
            String alias = name.getValue();
            if (check(TokenType.SYMBOL) && current().getValue().equals("as")) {
                advance();
                alias = expect(TokenType.SYMBOL).getValue();
            }
            imports.put(name.getValue(), alias);
        } while (check(TokenType.COMMA) && advance() != null);
        expect(TokenType.BLOCK_END);
        return new FromImportNode(templateName.getValue(), imports, start.getLine(), start.getColumn());
    }

    // === Expression parsing (precedence climbing) ===

    public Expression parseExpression() {
        return parseTernary();
    }

    private Expression parseTernary() {
        Expression expr = parseOr();
        // Nunjucks ternary: value if condition else other
        if (check(TokenType.SYMBOL) && current().getValue().equals("if")) {
            advance();
            Expression condition = parseOr();
            Expression falseValue = null;
            if (check(TokenType.SYMBOL) && current().getValue().equals("else")) {
                advance();
                falseValue = parseOr();
            }
            return new ConditionalExpression(expr, condition, falseValue, expr.getLine(), expr.getColumn());
        }
        return expr;
    }

    private Expression parseOr() {
        Expression left = parseAnd();
        while (check(TokenType.OPERATOR) && current().getValue().equals("or")) {
            Token op = advance();
            Expression right = parseAnd();
            left = new BinaryExpression(left, "or", right, op.getLine(), op.getColumn());
        }
        return left;
    }

    private Expression parseAnd() {
        Expression left = parseNot();
        while (check(TokenType.OPERATOR) && current().getValue().equals("and")) {
            Token op = advance();
            Expression right = parseNot();
            left = new BinaryExpression(left, "and", right, op.getLine(), op.getColumn());
        }
        return left;
    }

    private Expression parseNot() {
        if (check(TokenType.OPERATOR) && current().getValue().equals("not")) {
            Token op = advance();
            Expression operand = parseNot();
            return new UnaryExpression("not", operand, op.getLine(), op.getColumn());
        }
        return parseComparison();
    }

    private Expression parseComparison() {
        Expression left = parseIn();
        while (check(TokenType.OPERATOR) && isComparisonOp(current().getValue())) {
            Token op = advance();
            Expression right = parseIn();
            left = new BinaryExpression(left, op.getValue(), right, op.getLine(), op.getColumn());
        }
        return left;
    }

    private Expression parseIn() {
        Expression left = parseAddition();
        if (check(TokenType.OPERATOR) && (current().getValue().equals("in") || current().getValue().equals("not in"))) {
            Token op = advance();
            Expression right = parseAddition();
            left = new BinaryExpression(left, op.getValue(), right, op.getLine(), op.getColumn());
        }
        return left;
    }

    private Expression parseAddition() {
        Expression left = parseConcat();
        while (check(TokenType.OPERATOR) && (current().getValue().equals("+") || current().getValue().equals("-"))) {
            Token op = advance();
            Expression right = parseConcat();
            left = new BinaryExpression(left, op.getValue(), right, op.getLine(), op.getColumn());
        }
        return left;
    }

    private Expression parseConcat() {
        Expression left = parseMultiplication();
        while (check(TokenType.TILDE)) {
            Token op = advance();
            Expression right = parseMultiplication();
            left = new BinaryExpression(left, "~", right, op.getLine(), op.getColumn());
        }
        return left;
    }

    private Expression parseMultiplication() {
        Expression left = parsePower();
        while (check(TokenType.OPERATOR) && isMultiplyOp(current().getValue())) {
            Token op = advance();
            Expression right = parsePower();
            left = new BinaryExpression(left, op.getValue(), right, op.getLine(), op.getColumn());
        }
        return left;
    }

    private Expression parsePower() {
        Expression left = parseUnary();
        if (check(TokenType.OPERATOR) && current().getValue().equals("**")) {
            Token op = advance();
            Expression right = parseUnary();
            left = new BinaryExpression(left, "**", right, op.getLine(), op.getColumn());
        }
        return left;
    }

    private Expression parseUnary() {
        if (check(TokenType.OPERATOR) && current().getValue().equals("-")) {
            Token op = advance();
            Expression operand = parseUnary();
            return new UnaryExpression("-", operand, op.getLine(), op.getColumn());
        }
        return parseFilter();
    }

    private Expression parseFilter() {
        Expression expr = parsePostfix();
        while (check(TokenType.PIPE)) {
            advance(); // skip |
            Token filterName = expect(TokenType.SYMBOL);
            List<Expression> args = new ArrayList<>();
            if (check(TokenType.LPAREN)) {
                advance();
                while (!check(TokenType.RPAREN)) {
                    args.add(parseExpression());
                    if (!check(TokenType.RPAREN)) {
                        expect(TokenType.COMMA);
                    }
                }
                expect(TokenType.RPAREN);
            }
            expr = new FilterExpression(expr, filterName.getValue(), args, filterName.getLine(), filterName.getColumn());
        }
        return expr;
    }

    private Expression parsePostfix() {
        Expression expr = parsePrimary();
        while (true) {
            if (check(TokenType.DOT)) {
                advance();
                Token prop = expect(TokenType.SYMBOL);
                expr = new MemberAccess(expr, new Literal(prop.getValue(), prop.getLine(), prop.getColumn()), false, prop.getLine(), prop.getColumn());
            } else if (check(TokenType.LBRACKET)) {
                Token bracket = advance();
                Expression index = parseExpression();
                expect(TokenType.RBRACKET);
                expr = new MemberAccess(expr, index, true, bracket.getLine(), bracket.getColumn());
            } else if (check(TokenType.LPAREN)) {
                Token paren = advance();
                List<Expression> args = new ArrayList<>();
                while (!check(TokenType.RPAREN)) {
                    args.add(parseExpression());
                    if (!check(TokenType.RPAREN)) {
                        expect(TokenType.COMMA);
                    }
                }
                expect(TokenType.RPAREN);
                expr = new FunctionCall(expr, args, paren.getLine(), paren.getColumn());
            } else {
                break;
            }
        }
        return expr;
    }

    Expression parsePrimary() {
        Token t = current();

        if (check(TokenType.STRING)) {
            advance();
            return new Literal(t.getValue(), t.getLine(), t.getColumn());
        }
        if (check(TokenType.INTEGER)) {
            advance();
            return new Literal(Long.parseLong(t.getValue()), t.getLine(), t.getColumn());
        }
        if (check(TokenType.FLOAT)) {
            advance();
            return new Literal(Double.parseDouble(t.getValue()), t.getLine(), t.getColumn());
        }
        if (check(TokenType.BOOLEAN)) {
            advance();
            boolean val = t.getValue().equals("true") || t.getValue().equals("True");
            return new Literal(val, t.getLine(), t.getColumn());
        }
        if (check(TokenType.NONE)) {
            advance();
            return new Literal(null, t.getLine(), t.getColumn());
        }
        if (check(TokenType.SYMBOL)) {
            advance();
            return new Identifier(t.getValue(), t.getLine(), t.getColumn());
        }
        if (check(TokenType.LPAREN)) {
            advance();
            Expression expr = parseExpression();
            expect(TokenType.RPAREN);
            return expr;
        }
        if (check(TokenType.LBRACKET)) {
            return parseArrayLiteral();
        }
        if (check(TokenType.LBRACE)) {
            return parseObjectLiteral();
        }

        throw new TemplateSyntaxException(
                "Unexpected token: " + t, templateName, t.getLine(), t.getColumn());
    }

    private ArrayLiteral parseArrayLiteral() {
        Token start = expect(TokenType.LBRACKET);
        List<Expression> elements = new ArrayList<>();
        while (!check(TokenType.RBRACKET)) {
            elements.add(parseExpression());
            if (!check(TokenType.RBRACKET)) {
                expect(TokenType.COMMA);
            }
        }
        expect(TokenType.RBRACKET);
        return new ArrayLiteral(elements, start.getLine(), start.getColumn());
    }

    private ObjectLiteral parseObjectLiteral() {
        Token start = expect(TokenType.LBRACE);
        List<Expression> keys = new ArrayList<>();
        List<Expression> values = new ArrayList<>();
        while (!check(TokenType.RBRACE)) {
            Expression key;
            if (check(TokenType.STRING)) {
                Token t = advance();
                key = new Literal(t.getValue(), t.getLine(), t.getColumn());
            } else {
                Token t = expect(TokenType.SYMBOL);
                key = new Literal(t.getValue(), t.getLine(), t.getColumn());
            }
            keys.add(key);
            expect(TokenType.COLON);
            values.add(parseExpression());
            if (!check(TokenType.RBRACE)) {
                expect(TokenType.COMMA);
            }
        }
        expect(TokenType.RBRACE);
        return new ObjectLiteral(keys, values, start.getLine(), start.getColumn());
    }

    // === Helper methods ===

    private List<Node> parseBody(String... endTags) {
        List<Node> body = new ArrayList<>();
        Set<String> endTagSet = Set.of(endTags);

        while (!check(TokenType.EOF)) {
            if (checkBlockTagIn(endTagSet)) {
                break;
            }

            if (check(TokenType.TEXT)) {
                Token t = advance();
                body.add(new TextNode(t.getValue(), t.getLine(), t.getColumn()));
            } else if (check(TokenType.VARIABLE_START)) {
                body.add(parseOutput());
            } else if (check(TokenType.BLOCK_START)) {
                Node node = parseBlock();
                body.add(node);
            } else {
                advance();
            }
        }
        return body;
    }

    private boolean checkBlockTag(String tagName) {
        if (pos + 1 < tokens.size()
                && tokens.get(pos).getType() == TokenType.BLOCK_START
                && tokens.get(pos + 1).getType() == TokenType.SYMBOL
                && tokens.get(pos + 1).getValue().equals(tagName)) {
            return true;
        }
        return false;
    }

    private boolean checkBlockTagIn(Set<String> tagNames) {
        if (pos + 1 < tokens.size()
                && tokens.get(pos).getType() == TokenType.BLOCK_START
                && tokens.get(pos + 1).getType() == TokenType.SYMBOL
                && tagNames.contains(tokens.get(pos + 1).getValue())) {
            return true;
        }
        return false;
    }

    private void expectBlockTag(String tagName) {
        expect(TokenType.BLOCK_START);
        Token t = expect(TokenType.SYMBOL);
        if (!t.getValue().equals(tagName)) {
            throw new TemplateSyntaxException(
                    "Expected '" + tagName + "' but got '" + t.getValue() + "'",
                    templateName, t.getLine(), t.getColumn());
        }
        expect(TokenType.BLOCK_END);
    }

    private Token current() {
        if (pos < tokens.size()) {
            return tokens.get(pos);
        }
        return tokens.get(tokens.size() - 1); // EOF
    }

    private boolean check(TokenType type) {
        return current().getType() == type;
    }

    private Token advance() {
        Token t = current();
        if (pos < tokens.size() - 1) {
            pos++;
        }
        return t;
    }

    private Token expect(TokenType type) {
        Token t = current();
        if (t.getType() != type) {
            throw new TemplateSyntaxException(
                    "Expected " + type + " but got " + t.getType() + " ('" + t.getValue() + "')",
                    templateName, t.getLine(), t.getColumn());
        }
        return advance();
    }

    private Token expect(TokenType type, String value) {
        Token t = expect(type);
        if (!t.getValue().equals(value)) {
            throw new TemplateSyntaxException(
                    "Expected '" + value + "' but got '" + t.getValue() + "'",
                    templateName, t.getLine(), t.getColumn());
        }
        return t;
    }

    private boolean isComparisonOp(String op) {
        return op.equals("==") || op.equals("!=") || op.equals("<") || op.equals(">")
                || op.equals("<=") || op.equals(">=") || op.equals("is") || op.equals("is not");
    }

    private boolean isMultiplyOp(String op) {
        return op.equals("*") || op.equals("/") || op.equals("//") || op.equals("%");
    }
}
