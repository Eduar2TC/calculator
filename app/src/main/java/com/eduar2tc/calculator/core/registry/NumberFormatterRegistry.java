package com.eduar2tc.calculator.core.registry;

import com.eduar2tc.calculator.core.formatter.DecimalNumberFormatter;
import com.eduar2tc.calculator.core.formatter.NumberFormatter;
import java.util.HashMap;
import java.util.Map;

public class NumberFormatterRegistry {
    private final Map<String, NumberFormatter> formatters = new HashMap<>();
    private NumberFormatter defaultFormatter;

    public NumberFormatterRegistry() {
        registerDefaults();
    }

    private void registerDefaults() {
        DecimalNumberFormatter decimal = new DecimalNumberFormatter();
        register("decimal", decimal);
        register("decimal_no_sep", new DecimalNumberFormatter(10, false));
        register("decimal_2", new DecimalNumberFormatter(2, true));
        register("decimal_3", new DecimalNumberFormatter(3, true));
        this.defaultFormatter = decimal;
    }

    public void register(String key, NumberFormatter formatter) {
        formatters.put(key, formatter);
    }

    public NumberFormatter getFormatter(String key) {
        return formatters.getOrDefault(key, defaultFormatter);
    }

    public NumberFormatter getDefaultFormatter() {
        return defaultFormatter;
    }

    public void setDefault(String key) {
        NumberFormatter formatter = formatters.get(key);
        if (formatter != null) {
            this.defaultFormatter = formatter;
        }
    }
}
