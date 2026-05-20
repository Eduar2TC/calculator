package com.eduar2tc.calculator.core;

import com.eduar2tc.calculator.core.registry.BasicOperation;
import org.junit.Before;
import org.junit.Test;

import static org.junit.Assert.*;

public class CalculatorCoreTest {
    private CalculatorCore calculatorCore;

    @Before
    public void setUp() {
        calculatorCore = new CalculatorCore();
    }

    @Test
    public void testBasicAddition() {
        CalculatorCore.CalculationResult result = calculatorCore.calculate("5+3");
        assertTrue(result.isSuccess);
        assertEquals(8.0, result.numericValue, 0.001);
    }

    @Test
    public void testBasicSubtraction() {
        CalculatorCore.CalculationResult result = calculatorCore.calculate("5-3");
        assertTrue(result.isSuccess);
        assertEquals(2.0, result.numericValue, 0.001);
    }

    @Test
    public void testBasicMultiplication() {
        CalculatorCore.CalculationResult result = calculatorCore.calculate("5*3");
        assertTrue(result.isSuccess);
        assertEquals(15.0, result.numericValue, 0.001);
    }

    @Test
    public void testBasicDivision() {
        CalculatorCore.CalculationResult result = calculatorCore.calculate("6/3");
        assertTrue(result.isSuccess);
        assertEquals(2.0, result.numericValue, 0.001);
    }

    @Test
    public void testInvalidParentheses() {
        CalculatorCore.CalculationResult result = calculatorCore.calculate("(5+3");
        assertFalse(result.isSuccess);
        assertNotNull(result.errorMessage);
    }

    @Test
    public void testDivisionByZero() {
        CalculatorCore.CalculationResult result = calculatorCore.calculate("5/0");
        assertFalse(result.isSuccess);
    }

    @Test
    public void testComplexExpression() {
        CalculatorCore.CalculationResult result = calculatorCore.calculate("(5+3)*2-4/2");
        assertTrue(result.isSuccess);
        assertEquals(14.0, result.numericValue, 0.001);
    }

    @Test
    public void testFormattedOutput() {
        CalculatorCore.CalculationResult result = calculatorCore.calculate("5+3");
        assertTrue(result.isSuccess);
        assertNotNull(result.displayValue);
        assertFalse(result.displayValue.isEmpty());
    }

    @Test
    public void testDecimalNumbers() {
        CalculatorCore.CalculationResult result = calculatorCore.calculate("5.5+2.5");
        assertTrue(result.isSuccess);
        assertEquals(8.0, result.numericValue, 0.001);
    }

    @Test
    public void testNegativeNumbers() {
        CalculatorCore.CalculationResult result = calculatorCore.calculate("-5+3");
        assertTrue(result.isSuccess);
        assertEquals(-2.0, result.numericValue, 0.001);
    }

    @Test
    public void testPrecedence() {
        CalculatorCore.CalculationResult result = calculatorCore.calculate("2+3*4");
        assertTrue(result.isSuccess);
        assertEquals(14.0, result.numericValue, 0.001);
    }

    @Test
    public void testRegisterCustomOperation() throws ValidationException {
        calculatorCore.registerOperation(
            new BasicOperation("^", 3, false, (a, b) -> Math.pow(a, b))
        );
        
        CalculatorCore.CalculationResult result = calculatorCore.calculate("2^3");
        assertTrue(result.isSuccess);
        assertEquals(8.0, result.numericValue, 0.001);
    }
}
