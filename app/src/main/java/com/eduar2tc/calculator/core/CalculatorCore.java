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
import java.util.regex.Matcher;
import java.util.regex.Pattern;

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

        // Pre-process percentage operations
        normalized = preprocessPercentage(normalized);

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

    private String preprocessPercentage(String expression) {
        if (!expression.contains("%")) {
            return expression;
        }

        String result = expression;
        boolean changed = true;
        int iterations = 0;

        while (changed && iterations < 10) {
            changed = false;
            iterations++;

            // Pattern: (operand)(operator)(number)%
            // This handles: A+B%, A-B%, A*B%, A/B%
            Pattern patternWithOperator = Pattern.compile("([\\d.]+)\\s*([+\\-*/])\\s*([\\d.]+)\\s*%");
            Matcher matcher = patternWithOperator.matcher(result);

            if (matcher.find()) {
                String operand = matcher.group(1);
                String operator = matcher.group(2);
                String number = matcher.group(3);

                String replacement;
                if (operator.equals("+") || operator.equals("-")) {
                    // A+B% -> A+(A*B/100)
                    replacement = operand + operator + "(" + operand + "*" + number + "/100)";
                } else {
                    // A*B% -> A*(B/100) or A/B% -> A/(B/100)
                    replacement = operand + operator + "(" + number + "/100)";
                }

                int startIndex = matcher.start();
                int endIndex = matcher.end();
                result = result.substring(0, startIndex) + replacement + result.substring(endIndex);
                changed = true;
            }
        }

        // Finally, handle standalone percentage (just a number%)
        // Pattern: number% not preceded or followed by operators/numbers
        Pattern patternStandalone = Pattern.compile("([\\d.]+)\\s*%");
        Matcher matcher = patternStandalone.matcher(result);
        StringBuffer sb = new StringBuffer();

        while (matcher.find()) {
            String number = matcher.group(1);
            String replacement = "(" + number + "/100)";
            matcher.appendReplacement(sb, Matcher.quoteReplacement(replacement));
        }
        matcher.appendTail(sb);
        result = sb.toString();

        return result;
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
