package com.eduar2tc.calculator.utils;

import android.text.Editable;
import android.text.TextWatcher;
import android.widget.EditText;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;

public class DecimalTextWatcher implements TextWatcher {
    private final EditText editText;
    private final DecimalFormat decimalFormat;

    public DecimalTextWatcher(EditText editText) {
        this.editText = editText;
        DecimalFormatSymbols symbols = new DecimalFormatSymbols(Locale.US);
        symbols.setGroupingSeparator(',');
        symbols.setDecimalSeparator('.');
        decimalFormat = new DecimalFormat("#,###.########", symbols);
    }

    @Override
    public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

    @Override
    public void onTextChanged(CharSequence s, int start, int before, int count) {}

    @Override
    public void afterTextChanged(Editable editable) {
        String original = editable.toString();
        if (original.isEmpty()) return;
        editText.removeTextChangedListener(this);
        try {
            int cursor = editText.getSelectionStart();
            String clean = original.replace(",", "");
            String[] tokens = clean.split("(?<=[+\\−×÷%])|(?=[+\\−×÷%])");
            StringBuilder result = new StringBuilder();
            String ops = "+−×÷%";
            for (String token : tokens) {
                if (token.isEmpty()) continue;
                if (!token.matches("[+\\−×÷%]")) {
                    result.append(formatNumber(token));
                    continue;
                }
                int len = result.length();
                if (len == 0 && token.equals("−")) {
                    result.append(token); // allow initial '-'
                    continue;
                }
                if (len == 0) continue;
                char prev = result.charAt(len - 1);
                boolean prevIsOp = ops.indexOf(prev) >= 0;
                if (!prevIsOp) {
                    result.append(token);
                    continue;
                }
                if (token.equals("-") && prev != '−') {
                    result.append(token); // allow op + '-'
                    continue;
                }
                if (!token.equals("−") && prev != token.charAt(0)) {
                    result.setCharAt(len - 1, token.charAt(0)); // replace previous op
                }
                // else: ignore repeated op or double '-'
            }
            String finalStr = result.toString();
            editText.setText(finalStr);
            int diff = finalStr.length() - original.length();
            int newCursor = Math.max(0, Math.min(finalStr.length(), cursor + diff));
            editText.setSelection(newCursor);
        } catch (Exception e) {
            // do nothing
        }
        editText.addTextChangedListener(this);
    }


    private String formatNumber(String number) {
        if (number.isEmpty() || number.equals("−")) return number;
        // If it ends with . or .0 or .00 etc, don't fully format - return as is
        if (number.endsWith(".") || number.matches(".*\\.0+$")) {
            return number;
        }
        // If it ends with a dot and has only one dot at end, keep it and format the rest
        if (number.endsWith(".") && number.indexOf('.') == number.length() - 1) {
            try {
                double parsed = Double.parseDouble(number.substring(0, number.length() - 1));
                return decimalFormat.format(parsed) + ".";
            } catch (Exception e) {
                return number;
            }
        }
        try {
            double parsed = Double.parseDouble(number);
            return decimalFormat.format(parsed);
        } catch (Exception e) {
            return number;
        }
    }
}