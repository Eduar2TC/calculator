package com.eduar2tc.calculator.core.evaluator;

import com.eduar2tc.calculator.core.ValidationException;
import com.eduar2tc.calculator.core.registry.OperationRegistry;
import java.util.ArrayList;
import java.util.List;
import java.util.Stack;

public class ShuntingYardParser {
    private final List<Token> tokens;
    private final OperationRegistry opRegistry;

    public ShuntingYardParser(List<Token> tokens, OperationRegistry opRegistry) {
        this.tokens = tokens;
        this.opRegistry = opRegistry;
    }

    public List<Token> toRPN() throws ValidationException {
        List<Token> output = new ArrayList<>();
        Stack<Token> operatorStack = new Stack<>();

        int parenCount = 0;
        Token previousToken = null;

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

                case UNARY_MINUS:
                    if (token.value.equals("-")) {
                        if (previousToken == null || 
                            previousToken.type == Token.Type.OPERATOR ||
                            previousToken.type == Token.Type.L_PAREN ||
                            previousToken.type == Token.Type.UNARY_MINUS) {
                            output.add(new Token(Token.Type.NUMBER, "0"));
                        }
                        operatorStack.push(new Token(Token.Type.OPERATOR, "-"));
                    }
                    break;

                case OPERATOR:
                    Operation op = opRegistry.getOperation(token.value);
                    if (op == null) {
                        throw new ValidationException("Operador desconocido: " + token.value);
                    }

                    while (!operatorStack.isEmpty()) {
                        Token topOp = operatorStack.peek();
                        if (topOp.type == Token.Type.L_PAREN) break;
                        if (topOp.type != Token.Type.OPERATOR) break;

                        Operation topOperation = opRegistry.getOperation(topOp.value);
                        
                        boolean shouldPop = false;
                        if (op.isLeftAssociative()) {
                            shouldPop = op.getPrecedence() <= topOperation.getPrecedence();
                        } else {
                            shouldPop = op.getPrecedence() < topOperation.getPrecedence();
                        }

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
            }

            previousToken = token;
        }

        if (parenCount != 0) {
            throw new ValidationException("Paréntesis desbalanceados");
        }

        return output;
    }
}
