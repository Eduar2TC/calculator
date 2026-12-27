package com.eduar2tc.calculator.utils;

import android.text.Editable;
import android.text.TextUtils;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;

/**
 * Helper methods for validating and inserting numeric and decimal tokens into the display input.
 */
public final class InputFormat {

    private static final String DECIMAL_POINT = ".";
    private static final String ZERO = "0";

    private InputFormat() {}

    public static void clear(EditText editText, TextView result) {
        editText.setText("");
        result.setText("");
    }

    public static void insertDigitIfNumeric(EditText editText, Button button) {
        CharSequence label = button.getText();
        if (TextUtils.isDigitsOnly(label)) {
            PerformOperations.insertTextAtCursor(editText, label.toString());
        }
    }

    public static void insertDecimalPoint(EditText editText) {
        Editable editable = editText.getText();
        if (editable == null) return;

        int start = Math.max(0, editText.getSelectionStart());
        int end = Math.max(0, editText.getSelectionEnd());
        int selStart = Math.min(start, end);
        int selEnd = Math.max(start, end);

        String currentText = editable.toString();
        String before = currentText.substring(0, selStart);
        String after = currentText.substring(selEnd);

        // Locate the current operand around the cursor to avoid duplicate decimal points.
        int operandStart = findLastOperatorIndex(before) + 1;
        int operandEndOffset = findFirstOperatorIndex(after);
        String operandBefore = before.substring(operandStart);
        String operandAfter = operandEndOffset >= 0 ? after.substring(0, operandEndOffset) : after;

        if (operandBefore.contains(DECIMAL_POINT) || operandAfter.contains(DECIMAL_POINT)) {
            return;
        }

        String toInsert = operandBefore.isEmpty() ? ZERO + DECIMAL_POINT : DECIMAL_POINT;
        editable.replace(selStart, selEnd, toInsert);
    }

    private static int findLastOperatorIndex(String text) {
        for (int i = text.length() - 1; i >= 0; i--) {
            if (isOperator(text.charAt(i))) return i;
        }
        return -1;
    }

    private static int findFirstOperatorIndex(String text) {
        for (int i = 0; i < text.length(); i++) {
            if (isOperator(text.charAt(i))) return i;
        }
        return -1;
    }

    private static boolean isOperator(char c) {
        return c == '+' || c == '−' || c == '×' || c == '÷' || c == '%' || c == '(' || c == ')';
    }
}
