package com.eduar2tc.calculator.ui.validators;

import com.eduar2tc.calculator.CalculatorCoreManager;
import com.eduar2tc.calculator.core.CalculatorCore;
import com.eduar2tc.calculator.utils.PerformOperations;

/**
 * Pure validator that checks whether an expression is ready for live preview evaluation.
 */
public final class OperationValidator {

    private OperationValidator() {}

    public static ValidationResult validate(String rawExpression, String lastValidResult) {
        if (rawExpression == null || rawExpression.isEmpty()) {
            return new ValidationResult(false, "");
        }

        String expression = rawExpression.replace(",", "");

        if (!PerformOperations.containsOperator(expression)) {
            return new ValidationResult(false, "");
        }

        if (endsWithBinaryOperator(expression)) {
            return new ValidationResult(false, lastValidResult);
        }

        CalculatorCore core = CalculatorCoreManager.getInstance().getCalculatorCore();
        CalculatorCore.CalculationResult result = core.calculate(expression);

        if (result.isSuccess) {
            return new ValidationResult(true, PerformOperations.toMathSyntax(result.displayValue));
        }

        return new ValidationResult(false, lastValidResult);
    }

    private static boolean endsWithBinaryOperator(String expression) {
        if (expression.isEmpty()) return false;
        char last = expression.charAt(expression.length() - 1);
        return last == '+' || last == '−' || last == '×' || last == '÷';
    }

    public static class ValidationResult {
        public final boolean isValid;
        public final String result;

        public ValidationResult(boolean isValid, String result) {
            this.isValid = isValid;
            this.result = result;
        }
    }
}
