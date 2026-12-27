package com.eduar2tc.calculator.utils;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class PerformOperationsTest {

    @Test
    public void testChooseSmartParenthesis() {
        assertEquals("(", PerformOperations.chooseSmartParenthesis(""));
        assertEquals("(", PerformOperations.chooseSmartParenthesis("2"));
        assertEquals("(", PerformOperations.chooseSmartParenthesis("2+"));
        assertEquals("(", PerformOperations.chooseSmartParenthesis("("));
        assertEquals("(", PerformOperations.chooseSmartParenthesis("(2+"));
        assertEquals(")", PerformOperations.chooseSmartParenthesis("(2"));
        assertEquals(")", PerformOperations.chooseSmartParenthesis("(2+3"));
        assertEquals(")", PerformOperations.chooseSmartParenthesis("(2(3+4)"));
        assertEquals("(", PerformOperations.chooseSmartParenthesis("(2(3+4))"));
        assertEquals(")", PerformOperations.chooseSmartParenthesis("(50%"));
        assertEquals("(", PerformOperations.chooseSmartParenthesis("(2+3)"));
    }
}
