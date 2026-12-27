package com.eduar2tc.calculator.utils;

import android.text.Editable;
import android.text.TextWatcher;
import android.widget.EditText;

/**
 * Formats numeric tokens in the calculator input with thousands separators (',') using exact
 * string manipulation (avoiding {@code double} precision loss) and normalizes operator sequences
 * while preserving parentheses for grouping and implicit multiplication.
 */
public class DecimalTextWatcher implements TextWatcher {
    private static final String BINARY_OPERATORS = "+−×÷%";
    private static final char MATH_MINUS = '−';
    private static final char OPEN_PAREN = '(';
    private static final char CLOSE_PAREN = ')';

    private final EditText editText;
    private boolean isFormatting = false;

    public DecimalTextWatcher(EditText editText) {
        this.editText = editText;
    }

    @Override
    public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

    @Override
    public void onTextChanged(CharSequence s, int start, int before, int count) {}

    @Override
    public void afterTextChanged(Editable editable) {
        if (isFormatting) return;

        String original = editable.toString();
        if (original.isEmpty()) return;

        isFormatting = true;
        try {
            int originalCursor = Math.max(0, editText.getSelectionStart());
            int nonCommaCharsBeforeCursor = countNonCommaChars(original, originalCursor);

            String clean = original.replace(",", "");
            String formatted = sanitizeAndFormatExpression(clean);

            if (!formatted.equals(original)) {
                editable.replace(0, editable.length(), formatted);
                int newCursor = findCursorIndex(formatted, nonCommaCharsBeforeCursor);
                editText.setSelection(newCursor);
            }
        } finally {
            isFormatting = false;
        }
    }

    private String sanitizeAndFormatExpression(String clean) {
        String[] tokens = clean.split("(?<=[+\\−×÷%()])|(?=[+\\−×÷%()])");
        StringBuilder result = new StringBuilder(clean.length() + 8);

        for (String token : tokens) {
            if (token.isEmpty()) continue;

            if (token.length() == 1) {
                char c = token.charAt(0);
                if (c == OPEN_PAREN || c == CLOSE_PAREN) {
                    result.append(c);
                    continue;
                }
                if (BINARY_OPERATORS.indexOf(c) >= 0) {
                    appendOperator(result, c);
                    continue;
                }
            }

            result.append(formatNumberToken(token));
        }

        return result.toString();
    }

    private void appendOperator(StringBuilder result, char op) {
        int len = result.length();
        if (len == 0) {
            if (op == MATH_MINUS) {
                result.append(op);
            }
            return;
        }

        char prev = result.charAt(len - 1);
        if (prev == OPEN_PAREN) {
            // Only unary minus is allowed immediately after '('.
            if (op == MATH_MINUS) {
                result.append(op);
            }
            return;
        }

        boolean prevIsOp = BINARY_OPERATORS.indexOf(prev) >= 0;
        if (!prevIsOp) {
            // Digits, ')' and anything else can be followed by any operator.
            result.append(op);
            return;
        }

        // Allow trailing '%' to be followed by any binary operator (e.g. "50%+10", "50%×2").
        if (prev == '%' && op != '%') {
            result.append(op);
            return;
        }

        // Allow unary minus after +, ×, ÷ (e.g. "5×−3", "5+−3").
        if (op == MATH_MINUS && prev != MATH_MINUS) {
            result.append(op);
            return;
        }

        // Replace previous operator when typing a different non-minus operator.
        if (op != MATH_MINUS && prev != op) {
            result.setCharAt(len - 1, op);
        }
    }

    private String formatNumberToken(String token) {
        if (token.isEmpty() || token.equals("−")) {
            return token;
        }

        // Preserve scientific notation results returned from CalculatorCore (e.g. 1.23E+12).
        if (token.indexOf('E') >= 0 || token.indexOf('e') >= 0) {
            return token;
        }

        int dotIndex = token.indexOf('.');
        String intPart = dotIndex >= 0 ? token.substring(0, dotIndex) : token;
        String decPart = dotIndex >= 0 ? token.substring(dotIndex) : "";

        intPart = stripRedundantLeadingZeros(intPart);
        String groupedInt = addThousandsSeparator(intPart);

        return groupedInt + decPart;
    }

    private String stripRedundantLeadingZeros(String intPart) {
        if (intPart.length() <= 1) return intPart;
        int firstNonZero = 0;
        while (firstNonZero < intPart.length() - 1 && intPart.charAt(firstNonZero) == '0') {
            firstNonZero++;
        }
        return intPart.substring(firstNonZero);
    }

    private String addThousandsSeparator(String intPart) {
        int len = intPart.length();
        if (len <= 3) return intPart;

        StringBuilder sb = new StringBuilder(len + len / 3);
        for (int i = 0; i < len; i++) {
            if (i > 0 && (len - i) % 3 == 0) {
                sb.append(',');
            }
            sb.append(intPart.charAt(i));
        }
        return sb.toString();
    }

    private int countNonCommaChars(String text, int endExclusive) {
        int count = 0;
        int limit = Math.min(endExclusive, text.length());
        for (int i = 0; i < limit; i++) {
            if (text.charAt(i) != ',') {
                count++;
            }
        }
        return count;
    }

    private int findCursorIndex(String formatted, int targetNonCommaCount) {
        if (targetNonCommaCount <= 0) return 0;
        int count = 0;
        for (int i = 0; i < formatted.length(); i++) {
            if (formatted.charAt(i) != ',') {
                count++;
                if (count == targetNonCommaCount) {
                    return i + 1;
                }
            }
        }
        return formatted.length();
    }
}
