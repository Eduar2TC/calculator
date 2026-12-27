package com.eduar2tc.calculator.core.evaluator;

import com.eduar2tc.calculator.core.ValidationException;
import org.junit.Test;

import java.util.List;

import static org.junit.Assert.*;

public class TokenizerTest {

    @Test
    public void testSimpleNumber() throws ValidationException {
        Tokenizer tokenizer = new Tokenizer("5");
        List<Token> tokens = tokenizer.tokenize();

        assertEquals(2, tokens.size());
        assertEquals(Token.Type.NUMBER, tokens.get(0).type);
        assertEquals("5", tokens.get(0).value);
    }

    @Test
    public void testDecimalNumber() throws ValidationException {
        Tokenizer tokenizer = new Tokenizer("5.5");
        List<Token> tokens = tokenizer.tokenize();

        assertEquals(2, tokens.size());
        assertEquals("5.5", tokens.get(0).value);
    }

    @Test
    public void testSimpleAddition() throws ValidationException {
        Tokenizer tokenizer = new Tokenizer("5+3");
        List<Token> tokens = tokenizer.tokenize();

        assertEquals(4, tokens.size());
        assertEquals("5", tokens.get(0).value);
        assertEquals(Token.Type.OPERATOR, tokens.get(1).type);
        assertEquals("3", tokens.get(2).value);
    }

    @Test
    public void testDivision() throws ValidationException {
        Tokenizer tokenizer = new Tokenizer("6/3");
        List<Token> tokens = tokenizer.tokenize();

        assertTrue(tokens.stream()
                .anyMatch(t -> t.type == Token.Type.OPERATOR && "/".equals(t.value)));
    }

    @Test
    public void testParentheses() throws ValidationException {
        Tokenizer tokenizer = new Tokenizer("(5+3)");
        List<Token> tokens = tokenizer.tokenize();

        assertTrue(tokens.stream().anyMatch(t -> t.type == Token.Type.L_PAREN));
        assertTrue(tokens.stream().anyMatch(t -> t.type == Token.Type.R_PAREN));
    }

    @Test
    public void testPercentToken() throws ValidationException {
        Tokenizer tokenizer = new Tokenizer("50%");
        List<Token> tokens = tokenizer.tokenize();

        assertEquals(3, tokens.size());
        assertEquals(Token.Type.PERCENT, tokens.get(1).type);
    }

    @Test
    public void testUnaryPlusAndMinus() throws ValidationException {
        Tokenizer tokenizer = new Tokenizer("+5+-3");
        List<Token> tokens = tokenizer.tokenize();

        assertEquals(Token.Type.UNARY_PLUS, tokens.get(0).type);
        assertEquals(Token.Type.NUMBER, tokens.get(1).type);
        assertEquals(Token.Type.OPERATOR, tokens.get(2).type);
        assertEquals(Token.Type.UNARY_MINUS, tokens.get(3).type);
        assertEquals(Token.Type.NUMBER, tokens.get(4).type);
    }

    @Test
    public void testInvalidCharacter() {
        Tokenizer tokenizer = new Tokenizer("5&3");
        assertThrows(ValidationException.class, tokenizer::tokenize);
    }

    @Test
    public void testLeadingDecimal() throws ValidationException {
        Tokenizer tokenizer = new Tokenizer(".5");
        List<Token> tokens = tokenizer.tokenize();

        assertEquals("0.5", tokens.get(0).value);
    }

    @Test
    public void testImplicitMultiplicationTokens() throws ValidationException {
        Tokenizer t1 = new Tokenizer("2(3+4)");
        List<Token> tokens1 = t1.tokenize();
        assertEquals(Token.Type.NUMBER, tokens1.get(0).type);
        assertEquals(Token.Type.OPERATOR, tokens1.get(1).type);
        assertEquals("*", tokens1.get(1).value);
        assertEquals(Token.Type.L_PAREN, tokens1.get(2).type);

        Tokenizer t2 = new Tokenizer("(2)(3)");
        List<Token> tokens2 = t2.tokenize();
        assertEquals(Token.Type.R_PAREN, tokens2.get(2).type);
        assertEquals(Token.Type.OPERATOR, tokens2.get(3).type);
        assertEquals("*", tokens2.get(3).value);
        assertEquals(Token.Type.L_PAREN, tokens2.get(4).type);
    }
}
