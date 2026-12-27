package com.eduar2tc.calculator.core.formatter;

import java.math.BigDecimal;

public interface NumberFormatter {
    String format(BigDecimal value);
    String getName();
}
