package com.eduar2tc.calculator.utils;

import android.text.Editable;
import android.view.View;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.TextView;

import com.eduar2tc.calculator.CalculatorCoreManager;
import com.eduar2tc.calculator.core.CalculatorCore;

/**
 * Adapter utilities for calculator input editing and symbol conversion between display syntax
 * ({@code − × ÷}) and internal math syntax ({@code - * /}).
 */
public final class PerformOperations {

    private static final String MATH_MINUS = "−";
    private static final String CODE_MINUS = "-";

    private PerformOperations() {}

    /**
     * Performs calculation using {@link CalculatorCore}.
     *
     * @param expression Mathematical expression (may include commas, %, +, -, −, *, ×, /, ÷)
     * @return Formatted result or empty string on empty input, or {@code null} on error
     */
    public static String performOperation(String expression) {
        if (expression == null || expression.isEmpty()) return "";

        CalculatorCore core = CalculatorCoreManager.getInstance().getCalculatorCore();
        CalculatorCore.CalculationResult result = core.calculate(expression);
        if (!result.isSuccess) {
            return null;
        }
        return toMathSyntax(result.displayValue);
    }

    /**
     * Converts code syntax back to display format (e.g., {@code "-"} to {@code "−"}).
     */
    public static String toMathSyntax(String result) {
        if (result == null) return "";
        return result.replace(CODE_MINUS, MATH_MINUS);
    }

    /**
     * Clears both input and result fields and scrolls input back to the start.
     */
    public static void performClearOperation(EditText editText, TextView result,
                                             HorizontalScrollView horizontalScrollView) {
        InputFormat.clear(editText, result);
        horizontalScrollView.post(() -> {
            horizontalScrollView.fullScroll(View.FOCUS_LEFT);
            editText.requestFocus();
            editText.setSelection(0);
        });
    }

    /**
     * Checks if the expression contains any mathematical operator (including {@code %}, {@code (}, {@code )}).
     */
    public static boolean containsOperator(String expression) {
        if (expression == null) return false;
        return expression.matches(".*[+\\−×÷%*()].*");
    }

    /**
     * Inserts text at the cursor position, replacing any selected text.
     */
    public static void insertTextAtCursor(EditText editText, String textToInsert) {
        Editable editable = editText.getText();
        if (editable == null || textToInsert == null) return;

        int start = Math.max(editText.getSelectionStart(), 0);
        int end = Math.max(editText.getSelectionEnd(), 0);

        editable.replace(Math.min(start, end), Math.max(start, end), textToInsert);
    }

    /**
     * Deletes character(s) at cursor position.
     */
    public static void deleteCharAtCursor(EditText editText) {
        Editable editable = editText.getText();
        if (editable == null) return;

        int start = editText.getSelectionStart();
        int end = editText.getSelectionEnd();
        if (start > 0 && start == end) {
            editable.delete(start - 1, start);
        } else if (start != end) {
            editable.delete(Math.min(start, end), Math.max(start, end));
        }
    }

    /**
     * Inserts either {@code "("} or {@code ")"} at the cursor based on balanced parentheses
     * and the character immediately before the cursor.
     */
    public static void insertSmartParenthesis(EditText editText) {
        Editable editable = editText.getText();
        if (editable == null) return;

        int start = Math.max(0, editText.getSelectionStart());
        int end = Math.max(0, editText.getSelectionEnd());
        int selStart = Math.min(start, end);
        int selEnd = Math.max(start, end);

        String beforeCursor = editable.subSequence(0, selStart).toString();
        String paren = chooseSmartParenthesis(beforeCursor);
        editable.replace(selStart, selEnd, paren);
    }

    /**
     * Chooses {@code ")"} when there is an unmatched {@code "("} and the previous character
     * terminates a value (digit, {@code ')'} or {@code '%'}); otherwise chooses {@code "("}.
     */
    public static String chooseSmartParenthesis(String beforeCursor) {
        if (beforeCursor == null || beforeCursor.isEmpty()) {
            return "(";
        }

        int openCount = 0;
        for (int i = 0; i < beforeCursor.length(); i++) {
            char c = beforeCursor.charAt(i);
            if (c == '(') openCount++;
            else if (c == ')' && openCount > 0) openCount--;
        }

        char lastChar = beforeCursor.charAt(beforeCursor.length() - 1);
        boolean endsValue = Character.isDigit(lastChar) || lastChar == ')' || lastChar == '%';

        return (openCount > 0 && endsValue) ? ")" : "(";
    }

    /**
     * Toggles the sign of the expression by adding/removing a leading {@code "−"}.
     */
    public static void toggleSign(EditText editText) {
        Editable editable = editText.getText();
        if (editable == null || editable.length() == 0) return;

        if (editable.charAt(0) == '−') {
            editable.delete(0, 1);
        } else {
            editable.insert(0, MATH_MINUS);
        }
    }
}
