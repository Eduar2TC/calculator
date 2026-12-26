package com.eduar2tc.calculator.core.evaluator;

import com.eduar2tc.calculator.core.ValidationException;
import com.eduar2tc.calculator.core.registry.OperationRegistry;
import java.math.BigDecimal;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;

public class RPNEvaluator {
    private static final int MAX_ABSOLUTE_EXPONENT = 1000;

    private final OperationRegistry opRegistry;

    public RPNEvaluator(OperationRegistry opRegistry) {
        this.opRegistry = opRegistry;
    }

    public BigDecimal evaluate(List<Token> rpn) throws ValidationException {
        Deque<BigDecimal> stack = new ArrayDeque<>();

        for (Token token : rpn) {
            if (token.type == Token.Type.NUMBER) {
                try {
                    BigDecimal value = new BigDecimal(token.value);
                    checkMagnitude(value);
                    stack.push(value);
                } catch (NumberFormatException e) {
                    throw new ValidationException("Número inválido: " + token.value);
                }
            } else if (token.type == Token.Type.UNARY_MINUS) {
                if (stack.isEmpty()) {
                    throw new ValidationException("Operandos insuficientes");
                }
                stack.push(stack.pop().negate());
            } else if (token.type == Token.Type.OPERATOR) {
                Operation op = opRegistry.getOperation(token.value);
                if (op == null) {
                    throw new ValidationException("Operador desconocido");
                }

                if (stack.size() < 2) {
                    throw new ValidationException("Operandos insuficientes");
                }

                BigDecimal b = stack.pop();
                BigDecimal a = stack.pop();

                BigDecimal result;
                try {
                    result = op.evaluate(a, b);
                } catch (ArithmeticException e) {
                    throw new ValidationException("Error aritmético");
                }

                checkMagnitude(result);
                stack.push(result);
            }
        }

        if (stack.size() != 1) {
            throw new ValidationException("Expresión inválida");
        }

        return stack.pop();
    }

    private void checkMagnitude(BigDecimal value) throws ValidationException {
        if (value == null) {
            throw new ValidationException("Resultado no definido");
        }
        BigDecimal normalized = value.stripTrailingZeros();
        if (normalized.compareTo(BigDecimal.ZERO) == 0) {
            return;
        }
        // Estimated scientific exponent: precision - scale - 1
        int scientificExponent = normalized.precision() - normalized.scale() - 1;
        if (scientificExponent > MAX_ABSOLUTE_EXPONENT) {
            throw new ValidationException("Resultado fuera de rango (overflow)");
        }
    }
}
