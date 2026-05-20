package com.eduar2tc.calculator.core.formatter;

import java.util.Locale;

public class DecimalNumberFormatter implements NumberFormatter {
    private static final int DEFAULT_DECIMALS = 2;
    private static final double MAX_NORMAL = 1e10;
    private static final double MIN_NORMAL = 1e-6;
    private final int maxDecimals;
    private final boolean useThousandsSeparator;

    public DecimalNumberFormatter() {
        this(DEFAULT_DECIMALS, true);
    }

    public DecimalNumberFormatter(int maxDecimals, boolean useThousandsSeparator) {
        this.maxDecimals = Math.max(0, Math.min(maxDecimals, 15));
        this.useThousandsSeparator = useThousandsSeparator;
    }

    @Override
    public String format(double value) {
        if (Double.isNaN(value)) {
            return "NaN";
        }
        if (Double.isInfinite(value)) {
            return value > 0 ? "Infinity" : "-Infinity";
        }

        if (value == Math.floor(value) && Math.abs(value) < 1e15) {
            long longValue = Math.round(value);
            return useThousandsSeparator ? 
                String.format(Locale.US, "%,d", longValue) :
                String.valueOf(longValue);
        }

        if (Math.abs(value) > MAX_NORMAL || (Math.abs(value) < MIN_NORMAL && value != 0)) {
            return String.format(Locale.US, "%.2E", value);
        }

        String formatted = String.format(Locale.US, "%." + maxDecimals + "f", value);

        if (formatted.contains(".")) {
            formatted = formatted.replaceAll("0+$", "").replaceAll("\\.$", "");
        }

        if (useThousandsSeparator) {
            formatted = addThousandsSeparator(formatted);
        }

        return formatted;
    }

    private String addThousandsSeparator(String value) {
        String sign = "";
        String work = value;
        
        if (work.startsWith("-")) {
            sign = "-";
            work = work.substring(1);
        } else if (work.startsWith("+")) {
            sign = "+";
            work = work.substring(1);
        }

        String[] parts = work.split("\\.");
        String intPart = parts[0];
        String decPart = parts.length > 1 ? "." + parts[1] : "";

        int len = intPart.length();
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < len; i++) {
            if (i > 0 && (len - i) % 3 == 0) {
                sb.append(',');
            }
            sb.append(intPart.charAt(i));
        }

        return sign + sb.toString() + decPart;
    }

    @Override
    public String getName() {
        return "Decimal";
    }
}
