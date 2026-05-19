package com.eduar2tc.calculator.core.registry;

import com.eduar2tc.calculator.core.ValidationException;
import com.eduar2tc.calculator.core.evaluator.Operation;
import java.util.Collection;
import java.util.HashMap;
import java.util.Map;

public class OperationRegistry {
    private final Map<String, Operation> operations = new HashMap<>();

    public OperationRegistry() {
        registerDefaults();
    }

    private void registerDefaults() {
        register(new BasicOperation("+", 1, true, (a, b) -> a + b));
        register(new BasicOperation("-", 1, true, (a, b) -> a - b));
        register(new BasicOperation("*", 2, true, (a, b) -> a * b));
        register(new BasicOperation("/", 2, true, (a, b) -> {
            if (Math.abs(b) < 1e-9) {
                throw new ValidationException("División por cero");
            }
            return a / b;
        }));
        register(new BasicOperation("%", 2, true, (a, b) -> {
            if (Math.abs(b) < 1e-9) {
                throw new ValidationException("Módulo por cero");
            }
            return a % b;
        }));
        register(new BasicOperation("÷", 2, true, (a, b) -> {
            if (Math.abs(b) < 1e-9) {
                throw new ValidationException("División por cero");
            }
            return a / b;
        }));
        register(new BasicOperation("×", 2, true, (a, b) -> a * b));
    }

    public void register(Operation operation) {
        operations.put(operation.getSymbol(), operation);
    }

    public Operation getOperation(String symbol) {
        return operations.get(symbol);
    }

    public Collection<Operation> getAllOperations() {
        return operations.values();
    }
}

