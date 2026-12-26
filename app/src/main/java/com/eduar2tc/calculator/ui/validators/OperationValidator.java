package com.eduar2tc.calculator.ui.validators;

import android.text.Editable;
import com.eduar2tc.calculator.CalculatorCoreManager;
import com.eduar2tc.calculator.core.CalculatorCore;
import com.eduar2tc.calculator.utils.PerformOperations;

public class OperationValidator {

    /**
     * Valida una expresión matemática
     * @param editable La expresión a validar
     * @param lastValidResult El último resultado válido calculado
     * @return ValidationResult con el estado y resultado
     */
    public static ValidationResult validate(Editable editable, String lastValidResult) {
        if (hasInvalidDoubleOperators(editable)) {
            return new ValidationResult(false, lastValidResult);
        }

        String expression = editable.toString().replace(",", "");

        if (expression.isEmpty()) {
            return new ValidationResult(false, "");
        }

        if (!PerformOperations.containsOperator(expression) && !expression.contains("%")) {
            return new ValidationResult(false, "");
        }

        if (endsWithOperator(expression) && !expression.endsWith("%")) {
            return new ValidationResult(false, lastValidResult);
        }

        // USA EL NUEVO EVALUADOR
        CalculatorCore core = CalculatorCoreManager.getInstance().getCalculatorCore();
        CalculatorCore.CalculationResult result = core.calculate(expression);

        if (result.isSuccess) {
            return new ValidationResult(true, PerformOperations.toMathSyntax(result.displayValue));
        }

        return new ValidationResult(false, lastValidResult);
    }

    private static boolean hasInvalidDoubleOperators(Editable editable) {
        if (editable.length() < 2) return false;

        String last2Chars = editable.subSequence(editable.length() - 2, editable.length()).toString();

        if (last2Chars.equals("+−")) {
            return false;
        }

        if (last2Chars.matches("([+\\−×÷])[+×÷]") || last2Chars.matches("([×÷])\\−")) {
            editable.delete(editable.length() - 1, editable.length());
            return true;
        }

        return false;
    }

    private static boolean endsWithOperator(String expression) {
        if (expression.isEmpty()) return false;
        String lastChar = expression.substring(expression.length() - 1);
        return lastChar.matches("[+\\−×÷]");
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