package com.eduar2tc.calculator.viewmodel;

/**
 * Immutable snapshot of the calculator screen state, preserved across configuration changes.
 */
public class CalculatorUiState {
    public final String expression;
    public final String resultPreview;
    public final boolean validOperation;
    public final String lastValidResult;
    public final boolean hasError;
    public final String errorMessage;

    public CalculatorUiState(String expression,
                             String resultPreview,
                             boolean validOperation,
                             String lastValidResult,
                             boolean hasError,
                             String errorMessage) {
        this.expression = expression != null ? expression : "";
        this.resultPreview = resultPreview != null ? resultPreview : "";
        this.validOperation = validOperation;
        this.lastValidResult = lastValidResult != null ? lastValidResult : "";
        this.hasError = hasError;
        this.errorMessage = errorMessage;
    }

    public static CalculatorUiState empty() {
        return new CalculatorUiState("", "", false, "", false, null);
    }
}
