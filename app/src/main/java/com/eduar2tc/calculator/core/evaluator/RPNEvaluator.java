package com.eduar2tc.calculator.core.evaluator;

import com.eduar2tc.calculator.core.ValidationException;
import com.eduar2tc.calculator.core.registry.OperationRegistry;
import java.util.List;
import java.util.Stack;

public class RPNEvaluator {
    private final OperationRegistry opRegistry;
    private static final double EPSILON = 1e-9;
    private static final double MAX_VALUE = 1e100;

    public RPNEvaluator(OperationRegistry opRegistry) {
        this.opRegistry = opRegistry;
    }

    public double evaluate(List<Token> rpn) throws ValidationException {
        Stack<Double> stack = new Stack<>();

        for (Token token : rpn) {
            if (token.type == Token.Type.NUMBER) {
                try {
                    double value = Double.parseDouble(token.value);
                    
                    if (Double.isInfinite(value) || Double.isNaN(value)) {
                        throw new ValidationException("Número fuera de rango");
                    }
                    
                    stack.push(value);
                } catch (NumberFormatException e) {
                    throw new ValidationException("Número inválido: " + token.value);
                }
            } else if (token.type == Token.Type.OPERATOR) {
                Operation op = opRegistry.getOperation(token.value);
                if (op == null) {
                    throw new ValidationException("Operador desconocido");
                }

                if (stack.size() < 2) {
                    throw new ValidationException("Operandos insuficientes");
                }

                double b = stack.pop();
                double a = stack.pop();

                double result;
                try {
                    result = op.evaluate(a, b);
                } catch (ValidationException e) {
                    throw e;
                }

                if (Double.isInfinite(result) || Double.isNaN(result)) {
                    throw new ValidationException("Resultado no definido");
                }

                if (Math.abs(result) > MAX_VALUE) {
                    throw new ValidationException("Resultado fuera de rango (overflow)");
                }

                stack.push(result);
            }
        }

        if (stack.size() != 1) {
            throw new ValidationException("Expresión inválida");
        }

        return stack.pop();
    }
}
