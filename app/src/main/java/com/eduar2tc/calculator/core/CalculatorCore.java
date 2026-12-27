package com.eduar2tc.calculator.core;

import com.eduar2tc.calculator.core.evaluator.ExpressionValidator;
import com.eduar2tc.calculator.core.evaluator.Operation;
import com.eduar2tc.calculator.core.evaluator.RPNEvaluator;
import com.eduar2tc.calculator.core.evaluator.ShuntingYardParser;
import com.eduar2tc.calculator.core.evaluator.Token;
import com.eduar2tc.calculator.core.evaluator.Tokenizer;
import com.eduar2tc.calculator.core.formatter.NumberFormatter;
import com.eduar2tc.calculator.core.registry.NumberFormatterRegistry;
import com.eduar2tc.calculator.core.registry.OperationRegistry;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * Facade for normalizing, validating, parsing, evaluating and formatting arithmetic expressions
 * with exact {@link BigDecimal} arithmetic.
 */
public class CalculatorCore {
    private static final Token HUNDRED = new Token(Token.Type.NUMBER, "100");

    private final ExpressionValidator validator;
    private final OperationRegistry opRegistry;
    private final NumberFormatterRegistry formatterRegistry;

    public CalculatorCore() {
        this.validator = new ExpressionValidator();
        this.opRegistry = new OperationRegistry();
        this.formatterRegistry = new NumberFormatterRegistry();
    }

    public CalculationResult calculate(String expression) {
        String normalized = normalizeExpression(expression);
        if (normalized.isEmpty()) {
            return CalculationResult.error("Expresión vacía");
        }

        ExpressionValidator.ValidationResult validationResult = validator.validate(normalized);
        if (!validationResult.isValid) {
            return CalculationResult.error(validationResult.errorMessage);
        }

        try {
            Tokenizer tokenizer = new Tokenizer(normalized, opRegistry.getOperatorChars());
            List<Token> tokens = tokenizer.tokenize();
            List<Token> expanded = expandPercentages(tokens);

            ShuntingYardParser parser = new ShuntingYardParser(expanded, opRegistry);
            List<Token> rpn = parser.toRPN();

            RPNEvaluator evaluator = new RPNEvaluator(opRegistry);
            BigDecimal numericResult = evaluator.evaluate(rpn);

            NumberFormatter formatter = formatterRegistry.getDefaultFormatter();
            String formatted = formatter.format(numericResult);

            return CalculationResult.success(numericResult, formatted);
        } catch (ValidationException e) {
            return CalculationResult.error(e.getMessage());
        }
    }

    private String normalizeExpression(String expression) {
        if (expression == null) return "";
        return expression
                .replace(",", "")
                .replace("÷", "/")
                .replace("×", "*")
                .replace("−", "-")
                .trim();
    }

    /**
     * Resolves postfix '%' tokens according to standard calculator semantics:
     * <ul>
     *   <li>Standalone / multiplicative ({@code 50%}, {@code 200*10%}, {@code 200/10%}): {@code x/100}.</li>
     *   <li>Additive ({@code A+B%}, {@code A-B%}, {@code 10*2+5%}, {@code -10+50%}): {@code base ± (base * B / 100)}.</li>
     * </ul>
     * Evaluates {@code base} eagerly to avoid exponential token expansion on chained percentages.
     */
    private List<Token> expandPercentages(List<Token> tokens) throws ValidationException {
        List<Token> out = new ArrayList<>(tokens.size());

        for (Token token : tokens) {
            if (token.type != Token.Type.PERCENT) {
                out.add(token);
                continue;
            }

            if (out.isEmpty()) {
                throw new ValidationException("Porcentaje inválido");
            }

            int operandStart = findLastOperandStart(out);
            List<Token> operand = new ArrayList<>(out.subList(operandStart, out.size()));
            if (operand.isEmpty()) {
                throw new ValidationException("Porcentaje inválido");
            }
            out.subList(operandStart, out.size()).clear();

            Token precedingOp = out.isEmpty() ? null : out.get(out.size() - 1);
            boolean isAdditive = precedingOp != null
                    && precedingOp.type == Token.Type.OPERATOR
                    && ("+".equals(precedingOp.value) || "-".equals(precedingOp.value));

            if (isAdditive) {
                int baseStart = findCurrentScopeStart(out, out.size() - 1);
                List<Token> baseTokens = new ArrayList<>(out.subList(baseStart, out.size() - 1));
                if (baseTokens.isEmpty()) {
                    // Leading unary expression without a left base falls back to operand / 100.
                    appendDividedByHundred(out, operand);
                } else {
                    BigDecimal baseValue = evaluateSubexpression(baseTokens);
                    out.add(new Token(Token.Type.L_PAREN, "("));
                    appendValueTokens(out, baseValue);
                    out.add(new Token(Token.Type.OPERATOR, "*"));
                    out.add(new Token(Token.Type.L_PAREN, "("));
                    out.addAll(operand);
                    out.add(new Token(Token.Type.R_PAREN, ")"));
                    out.add(new Token(Token.Type.OPERATOR, "/"));
                    out.add(HUNDRED);
                    out.add(new Token(Token.Type.R_PAREN, ")"));
                }
            } else {
                appendDividedByHundred(out, operand);
            }
        }

        return out;
    }

    private int findLastOperandStart(List<Token> list) throws ValidationException {
        int i = list.size() - 1;
        Token last = list.get(i);

        if (last.type == Token.Type.NUMBER) {
            i--;
        } else if (last.type == Token.Type.R_PAREN) {
            int depth = 1;
            i--;
            while (i >= 0 && depth > 0) {
                Token t = list.get(i);
                if (t.type == Token.Type.R_PAREN) depth++;
                else if (t.type == Token.Type.L_PAREN) depth--;
                i--;
            }
            if (depth != 0) {
                throw new ValidationException("Paréntesis desbalanceados");
            }
        } else {
            throw new ValidationException("Porcentaje inválido");
        }

        // Include any leading unary signs attached directly to this operand.
        while (i >= 0 && (list.get(i).type == Token.Type.UNARY_MINUS
                || list.get(i).type == Token.Type.UNARY_PLUS)) {
            i--;
        }

        return i + 1;
    }

    private int findCurrentScopeStart(List<Token> list, int endExclusive) {
        int depth = 0;
        for (int i = endExclusive - 1; i >= 0; i--) {
            Token.Type type = list.get(i).type;
            if (type == Token.Type.R_PAREN) {
                depth++;
            } else if (type == Token.Type.L_PAREN) {
                if (depth == 0) {
                    return i + 1;
                }
                depth--;
            }
        }
        return 0;
    }

    private BigDecimal evaluateSubexpression(List<Token> subTokens) throws ValidationException {
        List<Token> withEof = new ArrayList<>(subTokens.size() + 1);
        withEof.addAll(subTokens);
        withEof.add(new Token(Token.Type.EOF, ""));
        List<Token> rpn = new ShuntingYardParser(withEof, opRegistry).toRPN();
        return new RPNEvaluator(opRegistry).evaluate(rpn);
    }

    private void appendValueTokens(List<Token> out, BigDecimal value) {
        if (value.signum() < 0) {
            out.add(new Token(Token.Type.L_PAREN, "("));
            out.add(new Token(Token.Type.UNARY_MINUS, "-"));
            out.add(new Token(Token.Type.NUMBER, value.abs().toPlainString()));
            out.add(new Token(Token.Type.R_PAREN, ")"));
        } else {
            out.add(new Token(Token.Type.NUMBER, value.toPlainString()));
        }
    }

    private void appendDividedByHundred(List<Token> out, List<Token> operand) {
        out.add(new Token(Token.Type.L_PAREN, "("));
        out.add(new Token(Token.Type.L_PAREN, "("));
        out.addAll(operand);
        out.add(new Token(Token.Type.R_PAREN, ")"));
        out.add(new Token(Token.Type.OPERATOR, "/"));
        out.add(HUNDRED);
        out.add(new Token(Token.Type.R_PAREN, ")"));
    }

    public void registerOperation(Operation operation) {
        opRegistry.register(operation);
    }

    public void setDefaultFormatter(String key) {
        formatterRegistry.setDefault(key);
    }

    public static class CalculationResult {
        public final boolean isSuccess;
        public final BigDecimal numericValue;
        public final String displayValue;
        public final String errorMessage;

        private CalculationResult(boolean isSuccess, BigDecimal numericValue,
                                  String displayValue, String errorMessage) {
            this.isSuccess = isSuccess;
            this.numericValue = numericValue;
            this.displayValue = displayValue;
            this.errorMessage = errorMessage;
        }

        public static CalculationResult success(BigDecimal numericValue, String displayValue) {
            return new CalculationResult(true, numericValue, displayValue, null);
        }

        public static CalculationResult error(String message) {
            return new CalculationResult(false, BigDecimal.ZERO, "", message);
        }
    }
}
