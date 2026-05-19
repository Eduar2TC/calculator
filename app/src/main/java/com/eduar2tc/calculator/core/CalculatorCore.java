package com.eduar2tc.calculator.core;

import com.eduar2tc.calculator.core.evaluator.ExpressionValidator;
import com.eduar2tc.calculator.core.evaluator.RPNEvaluator;
import com.eduar2tc.calculator.core.evaluator.ShuntingYardParser;
import com.eduar2tc.calculator.core.evaluator.Token;
import com.eduar2tc.calculator.core.evaluator.Tokenizer;
import com.eduar2tc.calculator.core.evaluator.Operation;
import com.eduar2tc.calculator.core.formatter.NumberFormatter;
import com.eduar2tc.calculator.core.registry.NumberFormatterRegistry;
import com.eduar2tc.calculator.core.registry.OperationRegistry;
import java.util.List;

public class CalculatorCore {
    private final ExpressionValidator validator;
    private final OperationRegistry opRegistry;
    private final NumberFormatterRegistry formatterRegistry;

    public CalculatorCore() {
        this.validator = new ExpressionValidator();
        this.opRegistry = new OperationRegistry();
        this.formatterRegistry = new NumberFormatterRegistry();
    }

    public CalculationResult calculate(String expression) {
        String normalized = normalizeExpression(expression);

        ExpressionValidator.ValidationResult validationResult = validator.validate(normalized);
        if (!validationResult.isValid) {
            return CalculationResult.error(validationResult.errorMessage);
        }

        try {
            Tokenizer tokenizer = new Tokenizer(normalized);
            List<Token> tokens = tokenizer.tokenize();

            ShuntingYardParser parser = new ShuntingYardParser(tokens, opRegistry);
            List<Token> rpn = parser.toRPN();

            RPNEvaluator evaluator = new RPNEvaluator(opRegistry);
            double numericResult = evaluator.evaluate(rpn);

            NumberFormatter formatter = formatterRegistry.getDefaultFormatter();
            String formatted = formatter.format(numericResult);

            return CalculationResult.success(numericResult, formatted);

        } catch (ValidationException e) {
            return CalculationResult.error(e.getMessage());
        }
    }

    private String normalizeExpression(String expression) {
        if (expression == null) return "";
        return expression
                .replace("÷", "/")
                .replace("×", "*")
                .replace("−", "-");
    }

    public void registerOperation(Operation operation) {
        opRegistry.register(operation);
    }

    public void setDefaultFormatter(String key) {
        formatterRegistry.setDefault(key);
    }

    public static class CalculationResult {
        public final boolean isSuccess;
        public final double numericValue;
        public final String displayValue;
        public final String errorMessage;

        private CalculationResult(boolean isSuccess, double numericValue,
                                 String displayValue, String errorMessage) {
            this.isSuccess = isSuccess;
            this.numericValue = numericValue;
            this.displayValue = displayValue;
            this.errorMessage = errorMessage;
        }

        public static CalculationResult success(double numericValue, String displayValue) {
            return new CalculationResult(true, numericValue, displayValue, null);
        }

        public static CalculationResult error(String message) {
            return new CalculationResult(false, 0, "", message);
        }
    }
}

