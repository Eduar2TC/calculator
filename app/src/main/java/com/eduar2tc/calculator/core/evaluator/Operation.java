package com.eduar2tc.calculator.core.evaluator;

import com.eduar2tc.calculator.core.ValidationException;
import java.math.BigDecimal;

/**
 * Contract for a binary mathematical operator supported by the expression engine.
 */
public interface Operation {
    String getSymbol();
    int getPrecedence();
    boolean isLeftAssociative();
    BigDecimal evaluate(BigDecimal a, BigDecimal b) throws ValidationException;
}
