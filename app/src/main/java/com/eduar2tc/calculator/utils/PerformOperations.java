package com.eduar2tc.calculator.utils;

import android.text.Editable;
import android.view.View;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.TextView;

import com.eduar2tc.calculator.CalculatorCoreManager;
import com.eduar2tc.calculator.core.CalculatorCore;

/**
 * Utility class for calculator UI operations.
 *
 * RESPONSIBILITIES:
 * - UI operations: insert, delete, clear, toggle sign
 * - Calculation delegation: forwards to CalculatorCore for evaluation
 * - Format conversion: between display symbols and code syntax
 *
 * NOTE: CalculatorCore handles all mathematical logic (RPN evaluation, percentage support, etc.)
 * This class is the thin adapter layer between UI and CalculatorCore.
 */
public class PerformOperations {

    // Mathematical display symbols (for UI)
    private static final String MATH_MINUS = "−";

    // Code syntax (internal)
    private static final String CODE_MINUS = "-";

    /**
     * Performs calculation using CalculatorCore.
     * Handles percentage operations and mathematical expressions.
     * @param expression Mathematical expression (may include %, +, -, *, /)
     * @return Formatted result or "Error"
     */
    public static String performOperation(String expression) {
        if (expression == null || expression.isEmpty()) return "";

        try {
            CalculatorCore core = CalculatorCoreManager.getInstance().getCalculatorCore();
            CalculatorCore.CalculationResult result = core.calculate(expression);

            if (!result.isSuccess) {
                return "Error";
            }

            return toMathSyntax(result.displayValue);
        } catch (Exception e) {
            return "Error";
        }
    }

    /**
     * Converts code syntax back to display format (e.g., "-" to "−").
     */
    public static String toMathSyntax(String result) {
        return result.replace(CODE_MINUS, MATH_MINUS);
    }

    /**
     * Clears both input and result fields, scrolls to beginning.
     */
    public static void performClearOperation(EditText editText, TextView result, HorizontalScrollView horizontalScrollView) {
        InputFormat.clear(editText, result);
        editText.setTextSize(70f);
        horizontalScrollView.post(() -> {
            horizontalScrollView.fullScroll(View.FOCUS_LEFT);
            editText.clearFocus();
            editText.requestFocus();
            editText.setSelection(0);
        });
    }

    /**
     * Handles the "=" button press.
     * Calculates the expression and updates textViewResult with the result.
     */
    public static void performEqualOperation(EditText editText, TextView textViewResult) {
        String expression = editText.getText().toString();
        if (!containsOperator(expression)) {
            textViewResult.setText(expression);
            return;
        }
        String result = performOperation(expression);
        textViewResult.setText(result);
        editText.setTextSize(70f);
    }

    /**
     * Checks if the expression contains any mathematical operator.
     */
    public static boolean containsOperator(String expression) {
        return expression.matches(".*[+\\−\u00d7\u00f7%*].*");
    }

    /**
     * Inserts text at the cursor position, replacing any selected text.
     */
    public static void insertTextAtCursor(EditText editText, String textToInsert) {
        Editable editable = editText.getText();
        if (editable == null) return;

        int start = Math.max(editText.getSelectionStart(), 0);
        int end = Math.max(editText.getSelectionEnd(), 0);

        editable.replace(Math.min(start, end), Math.max(start, end), textToInsert);
    }

    /**
     * Deletes character(s) at cursor position.
     */
    public static void deleteCharAtCursor(EditText editText) {
        int start = editText.getSelectionStart();
        int end = editText.getSelectionEnd();
        Editable editable = editText.getText();
        if (start > 0 && start == end) {
            editable.delete(start - 1, start);
        } else if (start != end) {
            editable.delete(start, end);
        }
    }

    /**
     * Toggles the sign of the expression (adds/removes leading "−").
     */
    public static void toggleSign(EditText editText) {
        String currentText = editText.getText().toString();
        if (currentText.isEmpty()) return;
        if (currentText.startsWith("−")) {
            editText.setText(currentText.substring(1));
        } else {
            editText.setText("−" + currentText);
        }
        editText.setSelection(editText.getText().length());
    }
}