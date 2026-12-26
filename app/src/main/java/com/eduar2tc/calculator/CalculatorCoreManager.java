package com.eduar2tc.calculator;

import com.eduar2tc.calculator.core.CalculatorCore;

public class CalculatorCoreManager {
    private static volatile CalculatorCoreManager instance;
    private final CalculatorCore calculatorCore;

    private CalculatorCoreManager() {
        this.calculatorCore = new CalculatorCore();
    }

    public static CalculatorCoreManager getInstance() {
        if (instance == null) {
            synchronized (CalculatorCoreManager.class) {
                if (instance == null) {
                    instance = new CalculatorCoreManager();
                }
            }
        }
        return instance;
    }

    public CalculatorCore getCalculatorCore() {
        return calculatorCore;
    }
}
