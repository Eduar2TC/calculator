package com.eduar2tc.calculator.core.evaluator;

import com.eduar2tc.calculator.core.ValidationException;
import com.eduar2tc.calculator.core.registry.OperationRegistry;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

public class ShuntingYardParser {
    private static final int UNARY_MINUS_PRECEDENCE = 10;

    private final List<Token> tokens;
    private final OperationRegistry opRegistry;

    public ShuntingYardParser(List<Token> tokens, OperationRegistry opRegistry) {
        this.tokens = tokens;
        this.opRegistry = opRegistry;
    }

    public List<Token> toRPN() throws ValidationException {
        List<Token> output = new ArrayList<>();
        Deque<Token> operatorStack = new ArrayDeque<>();

        int parenCount = 0;

        for (Token token : tokens) {
            if (token.type == Token.Type.EOF) {
                while (!operatorStack.isEmpty()) {
                    Token op = operatorStack.pop();
                    if (op.type == Token.Type.L_PAREN) {
                        throw new ValidationException("Paréntesis sin cerrar");
                    }
                    output.add(op);
                }
                break;
            }

            switch (token.type) {
                case NUMBER:
                    output.add(token);
                    break;

                case UNARY_PLUS:
                    // Unary '+' has no numeric effect; discard after syntax recognition.
                    break;

                case UNARY_MINUS:
                    // Right-associative high-precedence negation (handles --3, 2*-3, 2^-3, -(5+3)).
                    operatorStack.push(token);
                    break;

                case OPERATOR:
                    Operation op = opRegistry.getOperation(token.value);
                    if (op == null) {
                        throw new ValidationException("Operador desconocido: " + token.value);
                    }

                    while (!operatorStack.isEmpty()) {
                        Token topOp = operatorStack.peek();
                        if (topOp.type == Token.Type.L_PAREN) break;

                        int topPrecedence;
                        if (topOp.type == Token.Type.UNARY_MINUS) {
                            topPrecedence = UNARY_MINUS_PRECEDENCE;
                        } else if (topOp.type == Token.Type.OPERATOR) {
                            Operation topOperation = opRegistry.getOperation(topOp.value);
                            if (topOperation == null) break;
                            topPrecedence = topOperation.getPrecedence();
                        } else {
                            break;
                        }

                        boolean shouldPop = op.isLeftAssociative()
                                ? op.getPrecedence() <= topPrecedence
                                : op.getPrecedence() < topPrecedence;

                        if (shouldPop) {
                            output.add(operatorStack.pop());
                        } else {
                            break;
                        }
                    }

                    operatorStack.push(token);
                    break;

                case L_PAREN:
                    operatorStack.push(token);
                    parenCount++;
                    break;

                case R_PAREN:
                    parenCount--;
                    if (parenCount < 0) {
                        throw new ValidationException("Paréntesis cerrado sin abrir");
                    }

                    while (!operatorStack.isEmpty() && operatorStack.peek().type != Token.Type.L_PAREN) {
                        output.add(operatorStack.pop());
                    }

                    if (operatorStack.isEmpty()) {
                        throw new ValidationException("Paréntesis desbalanceados");
                    }

                    operatorStack.pop();
                    break;

                case PERCENT:
                    throw new ValidationException("Porcentaje inesperado");

                default:
                    throw new ValidationException("Token no soportado: " + token.type);
            }
        }

        if (parenCount != 0) {
            throw new ValidationException("Paréntesis desbalanceados");
        }

        return output;
    }
}
