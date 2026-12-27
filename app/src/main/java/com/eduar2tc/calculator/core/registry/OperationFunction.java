package com.eduar2tc.calculator.core.registry;

import com.eduar2tc.calculator.core.ValidationException;
import java.math.BigDecimal;

/**
 * Functional interface defining the evaluation logic of a {@link BasicOperation}.
 */
@FunctionalInterface
public interface OperationFunction {
    BigDecimal apply(BigDecimal a, BigDecimal b) throws ValidationException;
}
