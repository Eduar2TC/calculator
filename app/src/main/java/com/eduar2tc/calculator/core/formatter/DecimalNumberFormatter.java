package com.eduar2tc.calculator.core.formatter;

import java.math.BigDecimal;
import java.math.RoundingMode;

public class DecimalNumberFormatter implements NumberFormatter {
    private static final int DEFAULT_DECIMALS = 10;
    private static final int MAX_DECIMALS_LIMIT = 15;
    private static final BigDecimal MAX_NORMAL = new BigDecimal("1E12");
    private static final BigDecimal MIN_NORMAL = new BigDecimal("1E-8");
    private static final int SCIENTIFIC_SIG_DIGITS = 8;

    private final int maxDecimals;
    private final boolean useThousandsSeparator;

    public DecimalNumberFormatter() {
        this(DEFAULT_DECIMALS, true);
    }

    public DecimalNumberFormatter(int maxDecimals, boolean useThousandsSeparator) {
        this.maxDecimals = Math.max(0, Math.min(maxDecimals, MAX_DECIMALS_LIMIT));
        this.useThousandsSeparator = useThousandsSeparator;
    }

    @Override
    public String format(BigDecimal value) {
        if (value == null) {
            return "Error";
        }

        BigDecimal normalized = value.stripTrailingZeros();
        if (normalized.compareTo(BigDecimal.ZERO) == 0) {
            return "0";
        }

        BigDecimal abs = normalized.abs();
        if (abs.compareTo(MAX_NORMAL) >= 0 || abs.compareTo(MIN_NORMAL) < 0) {
            return formatScientific(normalized);
        }

        BigDecimal rounded = normalized.setScale(maxDecimals, RoundingMode.HALF_UP)
                .stripTrailingZeros();
        if (rounded.compareTo(BigDecimal.ZERO) == 0) {
            return "0";
        }

        String plain = rounded.toPlainString();
        return useThousandsSeparator ? addThousandsSeparator(plain) : plain;
    }

    private String formatScientific(BigDecimal value) {
        BigDecimal rounded = value.round(new java.math.MathContext(SCIENTIFIC_SIG_DIGITS, RoundingMode.HALF_UP))
                .stripTrailingZeros();
        int exp = rounded.precision() - rounded.scale() - 1;
        BigDecimal mantissa = rounded.movePointLeft(exp).stripTrailingZeros();
        return mantissa.toPlainString() + "E" + (exp >= 0 ? "+" : "") + exp;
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

        int dotIndex = work.indexOf('.');
        String intPart = dotIndex >= 0 ? work.substring(0, dotIndex) : work;
        String decPart = dotIndex >= 0 ? work.substring(dotIndex) : "";

        int len = intPart.length();
        StringBuilder sb = new StringBuilder(len + len / 3 + decPart.length() + 1);
        for (int i = 0; i < len; i++) {
            if (i > 0 && (len - i) % 3 == 0) {
                sb.append(',');
            }
            sb.append(intPart.charAt(i));
        }

        return sign + sb + decPart;
    }

    @Override
    public String getName() {
        return "Decimal";
    }
}
