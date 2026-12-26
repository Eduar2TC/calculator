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
        return tokens;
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
