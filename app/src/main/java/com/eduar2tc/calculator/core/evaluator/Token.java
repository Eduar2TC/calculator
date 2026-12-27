package com.eduar2tc.calculator.core.evaluator;

public class Token {
    public enum Type {
        NUMBER, OPERATOR, L_PAREN, R_PAREN, UNARY_MINUS, UNARY_PLUS, PERCENT, EOF
    }

    public final Type type;
    public final String value;

    public Token(Type type, String value) {
        this.type = type;
        this.value = value;
    }

    @Override
    public String toString() {
        return String.format("Token(%s, '%s')", type, value);
    }
}
