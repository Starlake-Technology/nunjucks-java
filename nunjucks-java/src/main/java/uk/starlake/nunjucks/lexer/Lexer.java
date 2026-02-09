package uk.starlake.nunjucks.lexer;

import uk.starlake.nunjucks.exception.TemplateSyntaxException;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

public class Lexer {

    private static final Set<String> KEYWORDS = Set.of(
            "true", "false", "True", "False",
            "none", "null", "None",
            "and", "or", "not", "in", "is"
    );

    private static final Set<String> OPERATORS = Set.of(
            "+", "-", "*", "/", "//", "%", "**",
            "==", "!=", "<", ">", "<=", ">=",
            "and", "or", "not", "in", "is"
    );

    private final String source;
    private final String templateName;
    private int pos;
    private int line;
    private int column;
    private boolean trimBlocks;
    private boolean lstripBlocks;

    public Lexer(String source, String templateName, boolean trimBlocks, boolean lstripBlocks) {
        this.source = source;
        this.templateName = templateName;
        this.pos = 0;
        this.line = 1;
        this.column = 1;
        this.trimBlocks = trimBlocks;
        this.lstripBlocks = lstripBlocks;
    }

    public Lexer(String source) {
        this(source, null, false, false);
    }

    public List<Token> tokenize() {
        List<Token> tokens = new ArrayList<>();
        boolean lastWasBlockEnd = false;

        while (pos < source.length()) {
            int nextVar = source.indexOf("{{", pos);
            int nextBlock = source.indexOf("{%", pos);
            int nextComment = source.indexOf("{#", pos);

            int nearest = nearest(nextVar, nextBlock, nextComment);

            if (nearest == -1) {
                // Rest is text
                String text = source.substring(pos);
                if (lastWasBlockEnd && trimBlocks && text.startsWith("\n")) {
                    text = text.substring(1);
                    advance(1);
                }
                if (!text.isEmpty()) {
                    tokens.add(new Token(TokenType.TEXT, text, line, column));
                    advanceBy(text);
                }
                break;
            }

            // Collect text before the tag
            if (nearest > pos) {
                String text = source.substring(pos, nearest);
                if (lastWasBlockEnd && trimBlocks && text.startsWith("\n")) {
                    text = text.substring(1);
                    advance(1);
                }
                if (lstripBlocks && (nearest == nextBlock || nearest == nextComment)) {
                    text = rstripWhitespaceLine(text);
                }
                if (!text.isEmpty()) {
                    tokens.add(new Token(TokenType.TEXT, text, line, column));
                    advanceBy(text);
                }
            }

            lastWasBlockEnd = false;

            if (nearest == nextComment) {
                tokenizeComment(tokens);
            } else if (nearest == nextVar) {
                tokenizeVariable(tokens);
            } else {
                tokenizeBlock(tokens);
                lastWasBlockEnd = true;
            }
        }

        tokens.add(new Token(TokenType.EOF, "", line, column));
        return tokens;
    }

    private void tokenizeComment(List<Token> tokens) {
        int startLine = line;
        int startCol = column;
        boolean stripLeft = pos + 2 < source.length() && source.charAt(pos + 2) == '-';
        advance(2); // skip {#
        if (stripLeft) {
            advance(1); // skip -
            stripTrailingWhitespace(tokens);
        }

        int end = source.indexOf("#}", pos);
        if (end == -1) {
            throw new TemplateSyntaxException("Unclosed comment", templateName, startLine, startCol);
        }
        boolean stripRight = end > 0 && source.charAt(end - 1) == '-';
        String commentText = source.substring(pos, stripRight ? end - 1 : end);
        advanceBy(commentText);
        if (stripRight) {
            advance(1); // skip -
        }
        advance(2); // skip #}

        if (stripRight) {
            skipLeadingWhitespace();
        }
    }

    private void tokenizeVariable(List<Token> tokens) {
        int startLine = line;
        int startCol = column;
        boolean stripLeft = pos + 2 < source.length() && source.charAt(pos + 2) == '-';
        advance(2); // skip {{
        if (stripLeft) {
            advance(1); // skip -
            stripTrailingWhitespace(tokens);
        }
        skipWhitespace();

        tokens.add(new Token(TokenType.VARIABLE_START, "{{", startLine, startCol));

        tokenizeExpression(tokens, "}}");

        if (pos >= source.length() || !source.startsWith("}}", pos)) {
            // Check for strip right: -}}
            throw new TemplateSyntaxException("Unclosed variable", templateName, startLine, startCol);
        }

        boolean stripRight = pos > 0 && source.charAt(pos - 1) == '-';
        // The '-' was already consumed as part of expression skipping, but let's handle it:
        // Actually we need to check if there's a - before }}
        stripRight = false;
        if (pos > 0 && pos - 1 >= 0) {
            // Re-check: we need to look for -}} pattern
            // The expression tokenizer stops at }}, so check if whitespace was followed by -
        }

        // Check for -}} pattern
        int closePos = source.indexOf("}}", pos);
        if (closePos == -1) {
            throw new TemplateSyntaxException("Unclosed variable", templateName, startLine, startCol);
        }
        String between = source.substring(pos, closePos).trim();
        if (between.equals("-")) {
            stripRight = true;
            pos = closePos;
        } else if (!between.isEmpty()) {
            // There are still tokens to consume
            // re-tokenize
        }

        tokens.add(new Token(TokenType.VARIABLE_END, "}}", line, column));
        advance(2); // skip }}

        if (stripRight) {
            skipLeadingWhitespace();
        }
    }

    private void tokenizeBlock(List<Token> tokens) {
        int startLine = line;
        int startCol = column;
        boolean stripLeft = pos + 2 < source.length() && source.charAt(pos + 2) == '-';
        advance(2); // skip {%
        if (stripLeft) {
            advance(1); // skip -
            stripTrailingWhitespace(tokens);
        }
        skipWhitespace();

        tokens.add(new Token(TokenType.BLOCK_START, "{%", startLine, startCol));

        tokenizeExpression(tokens, "%}");

        boolean stripRight = false;
        // Check for -%} pattern
        int closePos = source.indexOf("%}", pos);
        if (closePos == -1) {
            throw new TemplateSyntaxException("Unclosed block tag", templateName, startLine, startCol);
        }
        String between = source.substring(pos, closePos).trim();
        if (between.equals("-")) {
            stripRight = true;
            pos = closePos;
        }

        tokens.add(new Token(TokenType.BLOCK_END, "%}", line, column));
        advance(2); // skip %}

        if (stripRight) {
            skipLeadingWhitespace();
        }
    }

    private void tokenizeExpression(List<Token> tokens, String endDelimiter) {
        while (pos < source.length()) {
            skipWhitespace();
            if (pos >= source.length()) break;

            // Check for end delimiter
            if (source.startsWith(endDelimiter, pos)) break;

            // Check for strip-right marker before end delimiter (e.g., -}} or -%})
            if (source.charAt(pos) == '-' && pos + 1 < source.length()
                    && source.startsWith(endDelimiter, pos + 1)) {
                // Leave the - for the caller to handle
                break;
            }

            char c = source.charAt(pos);

            if (c == '"' || c == '\'') {
                tokenizeString(tokens, c);
            } else if (Character.isDigit(c)) {
                tokenizeNumber(tokens);
            } else if (Character.isLetter(c) || c == '_') {
                tokenizeSymbolOrKeyword(tokens);
            } else if (c == '(') {
                tokens.add(new Token(TokenType.LPAREN, "(", line, column));
                advance(1);
            } else if (c == ')') {
                tokens.add(new Token(TokenType.RPAREN, ")", line, column));
                advance(1);
            } else if (c == '[') {
                tokens.add(new Token(TokenType.LBRACKET, "[", line, column));
                advance(1);
            } else if (c == ']') {
                tokens.add(new Token(TokenType.RBRACKET, "]", line, column));
                advance(1);
            } else if (c == '{') {
                tokens.add(new Token(TokenType.LBRACE, "{", line, column));
                advance(1);
            } else if (c == '}') {
                // Check this isn't part of end delimiter
                if (endDelimiter.startsWith("}") && source.startsWith(endDelimiter, pos)) {
                    break;
                }
                tokens.add(new Token(TokenType.RBRACE, "}", line, column));
                advance(1);
            } else if (c == ',') {
                tokens.add(new Token(TokenType.COMMA, ",", line, column));
                advance(1);
            } else if (c == '.') {
                tokens.add(new Token(TokenType.DOT, ".", line, column));
                advance(1);
            } else if (c == '|') {
                tokens.add(new Token(TokenType.PIPE, "|", line, column));
                advance(1);
            } else if (c == ':') {
                tokens.add(new Token(TokenType.COLON, ":", line, column));
                advance(1);
            } else if (c == '~') {
                tokens.add(new Token(TokenType.TILDE, "~", line, column));
                advance(1);
            } else if (c == '=' && (pos + 1 >= source.length() || source.charAt(pos + 1) != '=')) {
                tokens.add(new Token(TokenType.ASSIGN, "=", line, column));
                advance(1);
            } else {
                tokenizeOperator(tokens);
            }
        }
    }

    private void tokenizeString(List<Token> tokens, char quote) {
        int startLine = line;
        int startCol = column;
        advance(1); // skip opening quote
        StringBuilder sb = new StringBuilder();
        while (pos < source.length() && source.charAt(pos) != quote) {
            if (source.charAt(pos) == '\\' && pos + 1 < source.length()) {
                char next = source.charAt(pos + 1);
                switch (next) {
                    case 'n': sb.append('\n'); break;
                    case 't': sb.append('\t'); break;
                    case 'r': sb.append('\r'); break;
                    case '\\': sb.append('\\'); break;
                    default:
                        if (next == quote) {
                            sb.append(quote);
                        } else {
                            sb.append('\\');
                            sb.append(next);
                        }
                        break;
                }
                advance(2);
            } else {
                sb.append(source.charAt(pos));
                advance(1);
            }
        }
        if (pos >= source.length()) {
            throw new TemplateSyntaxException("Unterminated string literal", templateName, startLine, startCol);
        }
        advance(1); // skip closing quote
        tokens.add(new Token(TokenType.STRING, sb.toString(), startLine, startCol));
    }

    private void tokenizeNumber(List<Token> tokens) {
        int startLine = line;
        int startCol = column;
        int start = pos;
        boolean isFloat = false;
        while (pos < source.length() && (Character.isDigit(source.charAt(pos)) || source.charAt(pos) == '.')) {
            if (source.charAt(pos) == '.') {
                if (isFloat) break;
                // Check if next char is a digit (to distinguish from member access)
                if (pos + 1 < source.length() && Character.isDigit(source.charAt(pos + 1))) {
                    isFloat = true;
                } else {
                    break;
                }
            }
            advance(1);
        }
        String value = source.substring(start, pos);
        tokens.add(new Token(isFloat ? TokenType.FLOAT : TokenType.INTEGER, value, startLine, startCol));
    }

    private void tokenizeSymbolOrKeyword(List<Token> tokens) {
        int startLine = line;
        int startCol = column;
        int start = pos;
        while (pos < source.length() && (Character.isLetterOrDigit(source.charAt(pos)) || source.charAt(pos) == '_')) {
            advance(1);
        }
        String value = source.substring(start, pos);

        if (value.equals("true") || value.equals("True") || value.equals("false") || value.equals("False")) {
            tokens.add(new Token(TokenType.BOOLEAN, value, startLine, startCol));
        } else if (value.equals("none") || value.equals("null") || value.equals("None")) {
            tokens.add(new Token(TokenType.NONE, value, startLine, startCol));
        } else if (value.equals("not")) {
            // Check for "not in"
            int saved = pos;
            int savedLine = line;
            int savedCol = column;
            skipWhitespace();
            if (pos < source.length() && source.startsWith("in", pos)
                    && (pos + 2 >= source.length() || !Character.isLetterOrDigit(source.charAt(pos + 2)))) {
                advance(2);
                tokens.add(new Token(TokenType.OPERATOR, "not in", startLine, startCol));
            } else {
                pos = saved;
                line = savedLine;
                column = savedCol;
                tokens.add(new Token(TokenType.OPERATOR, "not", startLine, startCol));
            }
        } else if (value.equals("is")) {
            // Check for "is not"
            int saved = pos;
            int savedLine = line;
            int savedCol = column;
            skipWhitespace();
            if (pos < source.length() && source.startsWith("not", pos)
                    && (pos + 3 >= source.length() || !Character.isLetterOrDigit(source.charAt(pos + 3)))) {
                advance(3);
                tokens.add(new Token(TokenType.OPERATOR, "is not", startLine, startCol));
            } else {
                pos = saved;
                line = savedLine;
                column = savedCol;
                tokens.add(new Token(TokenType.OPERATOR, "is", startLine, startCol));
            }
        } else if (OPERATORS.contains(value)) {
            tokens.add(new Token(TokenType.OPERATOR, value, startLine, startCol));
        } else {
            tokens.add(new Token(TokenType.SYMBOL, value, startLine, startCol));
        }
    }

    private void tokenizeOperator(List<Token> tokens) {
        int startLine = line;
        int startCol = column;
        char c = source.charAt(pos);

        // Two-character operators
        if (pos + 1 < source.length()) {
            String two = source.substring(pos, pos + 2);
            if (two.equals("==") || two.equals("!=") || two.equals("<=") || two.equals(">=")
                    || two.equals("//") || two.equals("**")) {
                tokens.add(new Token(TokenType.OPERATOR, two, startLine, startCol));
                advance(2);
                return;
            }
        }

        // Single-character operators
        if (c == '+' || c == '-' || c == '*' || c == '/' || c == '%' || c == '<' || c == '>') {
            tokens.add(new Token(TokenType.OPERATOR, String.valueOf(c), startLine, startCol));
            advance(1);
            return;
        }

        throw new TemplateSyntaxException(
                "Unexpected character: '" + c + "'", templateName, startLine, startCol);
    }

    private void advance(int count) {
        for (int i = 0; i < count && pos < source.length(); i++) {
            if (source.charAt(pos) == '\n') {
                line++;
                column = 1;
            } else {
                column++;
            }
            pos++;
        }
    }

    private void advanceBy(String text) {
        for (int i = 0; i < text.length(); i++) {
            if (text.charAt(i) == '\n') {
                line++;
                column = 1;
            } else {
                column++;
            }
        }
        pos += text.length();
    }

    private void skipWhitespace() {
        while (pos < source.length() && (source.charAt(pos) == ' ' || source.charAt(pos) == '\t'
                || source.charAt(pos) == '\n' || source.charAt(pos) == '\r')) {
            advance(1);
        }
    }

    private void skipLeadingWhitespace() {
        while (pos < source.length() && (source.charAt(pos) == ' ' || source.charAt(pos) == '\t'
                || source.charAt(pos) == '\n' || source.charAt(pos) == '\r')) {
            advance(1);
            // Only strip up to and including the first newline
            if (source.charAt(pos - 1) == '\n') break;
        }
    }

    private void stripTrailingWhitespace(List<Token> tokens) {
        if (!tokens.isEmpty() && tokens.get(tokens.size() - 1).getType() == TokenType.TEXT) {
            Token last = tokens.get(tokens.size() - 1);
            String value = last.getValue();
            String stripped = stripTrailingWs(value);
            if (stripped.isEmpty()) {
                tokens.remove(tokens.size() - 1);
            } else {
                tokens.set(tokens.size() - 1,
                        new Token(TokenType.TEXT, stripped, last.getLine(), last.getColumn()));
            }
        }
    }

    private String stripTrailingWs(String s) {
        int end = s.length();
        while (end > 0 && (s.charAt(end - 1) == ' ' || s.charAt(end - 1) == '\t')) {
            end--;
        }
        return s.substring(0, end);
    }

    private String rstripWhitespaceLine(String text) {
        // Strip trailing whitespace on the last line only (for lstripBlocks)
        int lastNewline = text.lastIndexOf('\n');
        if (lastNewline == -1) {
            if (text.trim().isEmpty()) return "";
            return text;
        }
        String afterNewline = text.substring(lastNewline + 1);
        if (afterNewline.trim().isEmpty()) {
            return text.substring(0, lastNewline + 1);
        }
        return text;
    }

    private int nearest(int... positions) {
        int min = -1;
        for (int p : positions) {
            if (p >= 0 && (min == -1 || p < min)) {
                min = p;
            }
        }
        return min;
    }
}
