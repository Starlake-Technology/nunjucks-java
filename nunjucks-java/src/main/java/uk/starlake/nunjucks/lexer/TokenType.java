package uk.starlake.nunjucks.lexer;

public enum TokenType {
    TEXT,
    VARIABLE_START,   // {{
    VARIABLE_END,     // }}
    BLOCK_START,      // {%
    BLOCK_END,        // %}
    COMMENT,          // {# ... #}
    STRING,
    INTEGER,
    FLOAT,
    BOOLEAN,
    NONE,
    SYMBOL,           // identifier
    OPERATOR,         // +, -, *, /, etc.
    LPAREN,
    RPAREN,
    LBRACKET,
    RBRACKET,
    LBRACE,
    RBRACE,
    COMMA,
    DOT,
    PIPE,
    COLON,
    TILDE,
    ASSIGN,
    EOF
}
