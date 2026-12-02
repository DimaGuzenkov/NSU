package ru.nsu.guzenkov.lab2.calculator.exeptions;

public class UnknownVariable extends RuntimeException {
    public UnknownVariable(String name) {
        super("Unknown variable: " + name);
    }
}
