package com.eduar2tc.calculator.core;

import com.eduar2tc.calculator.core.registry.BasicOperation;
import org.junit.Before;
import org.junit.Test;

import java.math.BigDecimal;
import java.math.MathContext;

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
        assertEquals(0, result.numericValue.compareTo(new BigDecimal("8")));
        assertEquals("8", result.displayValue);
    }

    @Test
    public void testBasicSubtraction() {
        CalculatorCore.CalculationResult result = calculatorCore.calculate("5-3");
        assertTrue(result.isSuccess);
        assertEquals("2", result.displayValue);
    }

    @Test
    public void testBasicMultiplication() {
        CalculatorCore.CalculationResult result = calculatorCore.calculate("5*3");
        assertTrue(result.isSuccess);
        assertEquals("15", result.displayValue);
    }

    @Test
    public void testBasicDivision() {
        CalculatorCore.CalculationResult result = calculatorCore.calculate("6/3");
        assertTrue(result.isSuccess);
        assertEquals("2", result.displayValue);
    }

    @Test
    public void testExactBigDecimalAddition() {
        CalculatorCore.CalculationResult result = calculatorCore.calculate("0.1+0.2");
        assertTrue(result.isSuccess);
        assertEquals(0, result.numericValue.compareTo(new BigDecimal("0.3")));
        assertEquals("0.3", result.displayValue);
    }

    @Test
    public void testHighPrecisionDivision() {
        CalculatorCore.CalculationResult oneThird = calculatorCore.calculate("1/3");
        assertTrue(oneThird.isSuccess);
        assertEquals("0.3333333333", oneThird.displayValue);

        CalculatorCore.CalculationResult oneEighth = calculatorCore.calculate("1/8");
        assertTrue(oneEighth.isSuccess);
        assertEquals("0.125", oneEighth.displayValue);
    }

    @Test
    public void testThousandsSeparatorNormalized() {
        CalculatorCore.CalculationResult result = calculatorCore.calculate("1,000+2");
        assertTrue(result.isSuccess);
        assertEquals("1,002", result.displayValue);
    }

    @Test
    public void testDisplaySymbolsAndUnaryOperators() {
        assertEquals("-15", calculatorCore.calculate("5×−3").displayValue);
        assertEquals("8", calculatorCore.calculate("5++3").displayValue);
        assertEquals("8", calculatorCore.calculate("5−−3").displayValue);
        assertEquals("-8", calculatorCore.calculate("−(5+3)").displayValue);
        assertEquals("5", calculatorCore.calculate("+5").displayValue);
        assertEquals("3", calculatorCore.calculate("−−3").displayValue);
    }

    @Test
    public void testPercentages() {
        assertEquals("0.5", calculatorCore.calculate("50%").displayValue);
        assertEquals("110", calculatorCore.calculate("100+10%").displayValue);
        assertEquals("90", calculatorCore.calculate("100-10%").displayValue);
        assertEquals("10", calculatorCore.calculate("100*10%").displayValue);
        assertEquals("1,000", calculatorCore.calculate("100/10%").displayValue);
        assertEquals("21", calculatorCore.calculate("10*2+5%").displayValue);
        assertEquals("-15", calculatorCore.calculate("-10+50%").displayValue);
        assertEquals("0.55", calculatorCore.calculate("50%+10%").displayValue);
        assertEquals("0.005", calculatorCore.calculate("50%%").displayValue);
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
        assertTrue(result.errorMessage.contains("cero"));
    }

    @Test
    public void testDivisionByTinyNonZeroNumber() {
        CalculatorCore.CalculationResult result = calculatorCore.calculate("1/0.0000000001");
        assertTrue(result.isSuccess);
        assertEquals("10,000,000,000", result.displayValue);
    }

    @Test
    public void testScientificNotationForLargeAndTinyNumbers() {
        assertEquals("1E+13", calculatorCore.calculate("1000000000000*10").displayValue);
        assertEquals("1E-9", calculatorCore.calculate("1/1000000000").displayValue);
    }

    @Test
    public void testComplexExpression() {
        CalculatorCore.CalculationResult result = calculatorCore.calculate("(5+3)*2-4/2");
        assertTrue(result.isSuccess);
        assertEquals("14", result.displayValue);
    }

    @Test
    public void testDecimalNumbers() {
        CalculatorCore.CalculationResult result = calculatorCore.calculate("5.5+2.5");
        assertTrue(result.isSuccess);
        assertEquals("8", result.displayValue);
    }

    @Test
    public void testNegativeNumbers() {
        CalculatorCore.CalculationResult result = calculatorCore.calculate("-5+3");
        assertTrue(result.isSuccess);
        assertEquals("-2", result.displayValue);
    }

    @Test
    public void testPrecedence() {
        CalculatorCore.CalculationResult result = calculatorCore.calculate("2+3*4");
        assertTrue(result.isSuccess);
        assertEquals("14", result.displayValue);
    }

    @Test
    public void testRegisterCustomOperation() {
        calculatorCore.registerOperation(
                new BasicOperation("^", 3, false, (a, b) -> {
                    int exp = b.intValueExact();
                    return a.pow(exp, MathContext.DECIMAL128);
                })
        );

        CalculatorCore.CalculationResult result = calculatorCore.calculate("2^3");
        assertTrue(result.isSuccess);
        assertEquals("8", result.displayValue);

        CalculatorCore.CalculationResult negExp = calculatorCore.calculate("2^-3");
        assertTrue(negExp.isSuccess);
        assertEquals("0.125", negExp.displayValue);
    }

    @Test
    public void testLeadingZerosAndDecimals() {
        assertEquals("5.5", calculatorCore.calculate("005+0.5").displayValue);
        assertEquals("0.5", calculatorCore.calculate(".5").displayValue);
    }

    @Test
    public void testParenthesesAndImplicitMultiplication() {
        assertEquals("14", calculatorCore.calculate("2(3+4)").displayValue);
        assertEquals("45", calculatorCore.calculate("(2+3)(4+5)").displayValue);
        assertEquals("20", calculatorCore.calculate("(2+3)4").displayValue);
        assertEquals("15", calculatorCore.calculate("((2+3)×4)−5").displayValue);
        assertEquals("9,000", calculatorCore.calculate("(1,000+2,000)×3").displayValue);
        assertEquals("10", calculatorCore.calculate("50%(20)").displayValue);
        assertEquals("220", calculatorCore.calculate("2(100+10%)").displayValue);
        assertEquals("5", calculatorCore.calculate("((5))").displayValue);
        assertEquals("-10", calculatorCore.calculate("2(−5)").displayValue);
        assertFalse(calculatorCore.calculate("()").isSuccess);
        assertFalse(calculatorCore.calculate("2+(3*4").isSuccess);
        assertFalse(calculatorCore.calculate("2+3)*4").isSuccess);
    }
}
