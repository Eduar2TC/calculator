package com.eduar2tc.calculator.viewmodel;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.eduar2tc.calculator.CalculatorCoreManager;
import com.eduar2tc.calculator.core.CalculatorCore;
import com.eduar2tc.calculator.ui.validators.OperationValidator;
import com.eduar2tc.calculator.utils.PerformOperations;

/**
 * Holds and evaluates calculator state so {@code MainActivity} stays focused on binding views
 * and rendering state across configuration changes.
 */
public class CalculatorViewModel extends ViewModel {
    private final MutableLiveData<CalculatorUiState> uiState =
            new MutableLiveData<>(CalculatorUiState.empty());

    private String lastValidResult = "";
    private boolean validOperation = false;

    public LiveData<CalculatorUiState> getUiState() {
        return uiState;
    }

    public void onExpressionChanged(String expression) {
        String safeExpr = expression != null ? expression : "";
        OperationValidator.ValidationResult validation =
                OperationValidator.validate(safeExpr, lastValidResult);

        validOperation = validation.isValid;
        if (validation.isValid && validation.result != null && !validation.result.isEmpty()) {
            lastValidResult = validation.result;
        } else if (safeExpr.isEmpty()) {
            lastValidResult = "";
        }

        uiState.setValue(new CalculatorUiState(
                safeExpr,
                validation.result != null ? validation.result : "",
                validOperation,
                lastValidResult,
                false,
                null
        ));
    }

    /**
     * Evaluates the expression when the user taps '='.
     *
     * @return the formatted result if the expression succeeded and should be committed,
     *         or {@code null} if nothing should be committed (empty, no operator, or error).
     */
    public EqualOutcome onEqualPressed(String expression) {
        String safeExpr = expression != null ? expression : "";
        if (safeExpr.isEmpty() || !PerformOperations.containsOperator(safeExpr)) {
            return EqualOutcome.noOp();
        }

        CalculatorCore core = CalculatorCoreManager.getInstance().getCalculatorCore();
        CalculatorCore.CalculationResult calcResult = core.calculate(safeExpr);

        if (calcResult.isSuccess) {
            String displayResult = PerformOperations.toMathSyntax(calcResult.displayValue);
            lastValidResult = "";
            validOperation = false;
            return EqualOutcome.success(safeExpr, displayResult);
        }

        String errorMsg = calcResult.errorMessage;
        uiState.setValue(new CalculatorUiState(safeExpr, "", false, lastValidResult, true, errorMsg));
        return EqualOutcome.error(errorMsg);
    }

    public void onClearPressed() {
        lastValidResult = "";
        validOperation = false;
        uiState.setValue(CalculatorUiState.empty());
    }

    public boolean isValidOperation() {
        return validOperation;
    }

    public static class EqualOutcome {
        public enum Status { SUCCESS, ERROR, NO_OP }

        public final Status status;
        public final String expression;
        public final String result;
        public final String errorMessage;

        private EqualOutcome(Status status, String expression, String result, String errorMessage) {
            this.status = status;
            this.expression = expression;
            this.result = result;
            this.errorMessage = errorMessage;
        }

        public static EqualOutcome success(String expression, String result) {
            return new EqualOutcome(Status.SUCCESS, expression, result, null);
        }

        public static EqualOutcome error(String errorMessage) {
            return new EqualOutcome(Status.ERROR, null, null, errorMessage);
        }

        public static EqualOutcome noOp() {
            return new EqualOutcome(Status.NO_OP, null, null, null);
        }
    }
}
