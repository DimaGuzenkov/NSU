package ru.nsu.guzenkov.lab2.calculator.context;

public interface ExecutionContext {
    void push(double value);
    Double pop();
    Double peek();
    void setVariable(String variable, double value);
    double getVariable(String variable);
    String[] getArguments();
    void setArguments(String[] arguments);
}
