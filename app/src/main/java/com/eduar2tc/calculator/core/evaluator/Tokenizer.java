package com.eduar2tc.calculator.core.evaluator;

import com.eduar2tc.calculator.core.ValidationException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class Tokenizer {
    private static final Set<Character> DEFAULT_OPERATORS = new HashSet<>(
            Arrays.asList('+', '-', '*', '/', '÷', '×')
    );

    private final String input;
    private final Set<Character> operatorChars;
    private int pos = 0;

    public Tokenizer(String input) {
        this(input, DEFAULT_OPERATORS);
    }

    public Tokenizer(String input, Set<Character> operatorChars) {
        this.input = input != null ? input.trim() : "";
        this.operatorChars = operatorChars != null ? operatorChars : DEFAULT_OPERATORS;
    }

    public List<Token> tokenize() throws ValidationException {
        List<Token> tokens = new ArrayList<>();

        while (pos < input.length()) {
            skipWhitespace();
            if (pos >= input.length()) break;

            char c = input.charAt(pos);

            if (Character.isDigit(c)) {
                tokens.add(parseNumber());
            } else if (c == '(') {
                tokens.add(new Token(Token.Type.L_PAREN, "("));
                pos++;
            } else if (c == ')') {
                tokens.add(new Token(Token.Type.R_PAREN, ")"));
                pos++;
            } else if (c == '%') {
                tokens.add(new Token(Token.Type.PERCENT, "%"));
                pos++;
            } else if (isOperatorChar(c)) {
                tokens.add(parseOperator(tokens));
            } else if (c == '.') {
                tokens.add(parseDecimal());
            } else {
                throw new ValidationException("Carácter inválido: " + c);
            }
        }

        tokens.add(new Token(Token.Type.EOF, ""));
        return insertImplicitMultiplication(tokens);
    }

    /**
     * Inserts implicit '*' tokens for standard algebraic shorthand:
     * {@code 2(3)}, {@code (2)(3)}, {@code (2)3}, {@code 50%(2)}, and {@code 50%2}.
     */
    private List<Token> insertImplicitMultiplication(List<Token> rawTokens) {
        if (rawTokens.size() <= 2) {
            return rawTokens;
        }

        List<Token> result = new ArrayList<>(rawTokens.size());
        Token prev = null;
        for (Token curr : rawTokens) {
            if (prev != null && needsImplicitMultiply(prev.type, curr.type)) {
                result.add(new Token(Token.Type.OPERATOR, "*"));
            }
            result.add(curr);
            prev = curr;
        }
        return result;
    }

    private boolean needsImplicitMultiply(Token.Type prev, Token.Type curr) {
        boolean prevEndsValue = prev == Token.Type.NUMBER
                || prev == Token.Type.R_PAREN
                || prev == Token.Type.PERCENT;
        boolean currStartsValue = curr == Token.Type.L_PAREN
                || curr == Token.Type.NUMBER;
        if (!prevEndsValue || !currStartsValue) {
            return false;
        }
        // Adjacent NUMBER + NUMBER cannot occur from tokenizer; keep guard explicit.
        return !(prev == Token.Type.NUMBER && curr == Token.Type.NUMBER);
    }

    private Token parseNumber() throws ValidationException {
        StringBuilder sb = new StringBuilder();

        while (pos < input.length() && Character.isDigit(input.charAt(pos))) {
            sb.append(input.charAt(pos++));
        }

        if (pos < input.length() && input.charAt(pos) == '.') {
            sb.append('.');
            pos++;

            int decimalStartPos = sb.length();
            while (pos < input.length() && Character.isDigit(input.charAt(pos))) {
                sb.append(input.charAt(pos++));
            }

            if (sb.length() == decimalStartPos) {
                throw new ValidationException("Punto decimal sin dígitos");
            }
        }

        return new Token(Token.Type.NUMBER, sb.toString());
    }

    private Token parseOperator(List<Token> previousTokens) {
        char c = input.charAt(pos);
        Token lastToken = previousTokens.isEmpty()
                ? null
                : previousTokens.get(previousTokens.size() - 1);

        boolean expectsOperand = lastToken == null
                || lastToken.type == Token.Type.L_PAREN
                || lastToken.type == Token.Type.OPERATOR
                || lastToken.type == Token.Type.UNARY_MINUS
                || lastToken.type == Token.Type.UNARY_PLUS;

        if (expectsOperand) {
            if (c == '-') {
                pos++;
                return new Token(Token.Type.UNARY_MINUS, "-");
            } else if (c == '+') {
                pos++;
                return new Token(Token.Type.UNARY_PLUS, "+");
            }
        }

        pos++;
        return new Token(Token.Type.OPERATOR, String.valueOf(c));
    }

    private Token parseDecimal() throws ValidationException {
        pos++;

        if (pos < input.length() && Character.isDigit(input.charAt(pos))) {
            StringBuilder sb = new StringBuilder("0.");
            while (pos < input.length() && Character.isDigit(input.charAt(pos))) {
                sb.append(input.charAt(pos++));
            }
            return new Token(Token.Type.NUMBER, sb.toString());
        } else {
            throw new ValidationException("Punto decimal inválido");
        }
    }

    private boolean isOperatorChar(char c) {
        return operatorChars.contains(c);
    }

    private void skipWhitespace() {
        while (pos < input.length() && Character.isWhitespace(input.charAt(pos))) {
            pos++;
        }
    }
}
