package com.eduar2tc.calculator.core.registry;

import com.eduar2tc.calculator.core.ValidationException;
import com.eduar2tc.calculator.core.evaluator.Operation;

@FunctionalInterface
interface OperationFunction {
    double apply(double a, double b) throws ValidationException;
}

public class BasicOperation implements Operation {
    private final String symbol;
    private final int precedence;
    private final boolean leftAssociative;
    private final OperationFunction func;

    public BasicOperation(String symbol, int precedence,
                         boolean leftAssociative, OperationFunction func) {
        this.symbol = symbol;
        this.precedence = precedence;
        this.leftAssociative = leftAssociative;
        this.func = func;
    }

    @Override
    public String getSymbol() { return symbol; }

    @Override
    public int getPrecedence() { return precedence; }

    @Override
    public boolean isLeftAssociative() { return leftAssociative; }

    @Override
    public double evaluate(double a, double b) throws ValidationException {
        return func.apply(a, b);
    }
}

