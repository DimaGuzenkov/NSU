package ru.nsu.guzenkov.lab2.calculator.context;

import ru.nsu.guzenkov.lab2.calculator.exeptions.StackIsEmpty;
import ru.nsu.guzenkov.lab2.calculator.exeptions.UnknownVariable;

import java.util.HashMap;
import java.util.Map;
import java.util.Stack;

public class CalculatorExecutionContext implements ExecutionContext {
    private final Map<String, Double> variables = new HashMap<>();
    private final Stack<Double> stack = new Stack<>();
    private String[] arguments;

    @Override
    public void push(double value) {
        stack.add(value);
    }

    @Override
    public Double pop() {
        if (stack.isEmpty()) {
            throw new StackIsEmpty();
        }
        return stack.remove(stack.size() - 1);
    }

    @Override
    public Double peek() {
        if (stack.isEmpty()) {
            throw new StackIsEmpty();
        }
        return stack.peek();
    }

    @Override
    public void setVariable(String variable, double value) {
        variables.put(variable, value);
    }

    @Override
    public double getVariable(String variable) {
        if (!variables.containsKey(variable)) {
            throw new UnknownVariable(variable);
        }
        return variables.get(variable);
    }

    @Override
    public String[] getArguments() {
        return arguments;
    }

    @Override
    public void setArguments(String[] arguments) {
        this.arguments = arguments;
    }
}
