package com.eduar2tc.calculator.core.evaluator;

public class ExpressionValidator {
    
    public static class ValidationResult {
        public final boolean isValid;
        public final String errorMessage;

        private ValidationResult(boolean isValid, String errorMessage) {
            this.isValid = isValid;
            this.errorMessage = errorMessage;
        }

        public static ValidationResult valid() {
            return new ValidationResult(true, null);
        }

        public static ValidationResult invalid(String message) {
            return new ValidationResult(false, message);
        }

        public static ValidationResult empty() {
            return new ValidationResult(true, null);
        }
    }

    public ValidationResult validate(String expression) {
        if (expression == null || expression.isEmpty()) {
            return ValidationResult.empty();
        }

        ValidationResult parenResult = validateBalancedParentheses(expression);
        if (!parenResult.isValid) {
            return parenResult;
        }

        if (expression.matches(".*\\(\\).*")) {
            return ValidationResult.invalid("Paréntesis vacío");
        }

        ValidationResult decimalResult = validateDecimalPoints(expression);
        if (!decimalResult.isValid) {
            return decimalResult;
        }

        return ValidationResult.valid();
    }

    private ValidationResult validateBalancedParentheses(String expr) {
        int count = 0;
        for (char c : expr.toCharArray()) {
            if (c == '(') {
                count++;
            } else if (c == ')') {
                count--;
                if (count < 0) {
                    return ValidationResult.invalid("Paréntesis cerrado sin abrir");
                }
            }
        }
        
        if (count > 0) {
            return ValidationResult.invalid("Paréntesis sin cerrar");
        }
        
        return ValidationResult.valid();
    }

    private ValidationResult validateDecimalPoints(String expr) {
        String[] parts = expr.split("[+\\-*/%()\\s]+");
        
        for (String part : parts) {
            if (part.isEmpty() || part.equals("−") || part.equals("×") || part.equals("÷")) {
                continue;
            }
            
            int dotCount = 0;
            for (char c : part.toCharArray()) {
                if (c == '.') {
                    dotCount++;
                    if (dotCount > 1) {
                        return ValidationResult.invalid("Múltiples puntos decimales en número");
                    }
                }
            }
        }
        
        return ValidationResult.valid();
    }
}
