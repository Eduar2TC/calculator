package com.eduar2tc.calculator.core.evaluator;

import com.eduar2tc.calculator.core.ValidationException;

public interface Operation {
    String getSymbol();
    int getPrecedence();
    boolean isLeftAssociative();
    double evaluate(double a, double b) throws ValidationException;
}

