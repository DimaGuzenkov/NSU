package ru.nsu.guzenkov.lab2.calculator.exeptions;

public class UnknownCommand extends RuntimeException {
    public UnknownCommand(String name) {
        super("Unknown command: " + name);
    }
}
