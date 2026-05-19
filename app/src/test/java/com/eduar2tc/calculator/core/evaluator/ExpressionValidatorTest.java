package com.eduar2tc.calculator.core.evaluator;

import com.eduar2tc.calculator.core.ValidationException;
import org.junit.Before;
import org.junit.Test;

import static org.junit.Assert.*;

public class ExpressionValidatorTest {
    private ExpressionValidator validator;

    @Before
    public void setUp() {
        validator = new ExpressionValidator();
    }

    @Test
    public void testValidSimpleExpression() {
        ExpressionValidator.ValidationResult result = validator.validate("5+3");
        assertTrue(result.isValid);
    }

    @Test
    public void testBalancedParentheses() {
        ExpressionValidator.ValidationResult result = validator.validate("((5+3))");
        assertTrue(result.isValid);
    }

    @Test
    public void testUnbalancedParenthesesOpen() {
        ExpressionValidator.ValidationResult result = validator.validate("(5+3");
        assertFalse(result.isValid);
        assertTrue(result.errorMessage.contains("sin cerrar"));
    }

    @Test
    public void testUnbalancedParenthesesClose() {
        ExpressionValidator.ValidationResult result = validator.validate("5+3)");
        assertFalse(result.isValid);
    }

    @Test
    public void testEmptyParentheses() {
        ExpressionValidator.ValidationResult result = validator.validate("5+()");
        assertFalse(result.isValid);
    }

    @Test
    public void testMultipleDecimalPoints() {
        ExpressionValidator.ValidationResult result = validator.validate("5.5.5");
        assertFalse(result.isValid);
        assertTrue(result.errorMessage.contains("Múltiples puntos"));
    }

    @Test
    public void testValidNegativeNumber() {
        ExpressionValidator.ValidationResult result = validator.validate("-5+3");
        assertTrue(result.isValid);
    }

    @Test
    public void testValidNegativeAfterOperator() {
        ExpressionValidator.ValidationResult result = validator.validate("5+-3");
        assertTrue(result.isValid);
    }
}

