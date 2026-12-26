package com.eduar2tc.calculator.core.registry;

import com.eduar2tc.calculator.core.ValidationException;
import com.eduar2tc.calculator.core.evaluator.Operation;
import java.math.BigDecimal;
import java.math.MathContext;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

public class OperationRegistry {
    public static final MathContext MATH_CONTEXT = MathContext.DECIMAL128;

    private final Map<String, Operation> operations = new HashMap<>();

    public OperationRegistry() {
        registerDefaults();
    }

    private void registerDefaults() {
        register(new BasicOperation("+", 1, true, (a, b) -> a.add(b, MATH_CONTEXT)));
        register(new BasicOperation("-", 1, true, (a, b) -> a.subtract(b, MATH_CONTEXT)));
        register(new BasicOperation("*", 2, true, (a, b) -> a.multiply(b, MATH_CONTEXT)));
        register(new BasicOperation("/", 2, true, OperationRegistry::divide));
        register(new BasicOperation("÷", 2, true, OperationRegistry::divide));
        register(new BasicOperation("×", 2, true, (a, b) -> a.multiply(b, MATH_CONTEXT)));
    }

    private static BigDecimal divide(BigDecimal a, BigDecimal b) throws ValidationException {
        if (b.compareTo(BigDecimal.ZERO) == 0) {
            throw new ValidationException("División por cero");
        }
        return a.divide(b, MATH_CONTEXT);
    }

    public void register(Operation operation) {
        if (operation != null && operation.getSymbol() != null && !operation.getSymbol().isEmpty()) {
            operations.put(operation.getSymbol(), operation);
        }
    }

    public Operation getOperation(String symbol) {
        return operations.get(symbol);
    }

    public Collection<Operation> getAllOperations() {
        return Collections.unmodifiableCollection(operations.values());
    }

    /**
     * Returns the set of single-character operator symbols currently registered.
     */
    public Set<Character> getOperatorChars() {
        Set<Character> chars = new HashSet<>();
        for (String symbol : operations.keySet()) {
            if (symbol.length() == 1) {
                chars.add(symbol.charAt(0));
            }
        }
        return chars;
    }
}
