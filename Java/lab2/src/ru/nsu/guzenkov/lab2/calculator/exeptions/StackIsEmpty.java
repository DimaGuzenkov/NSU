package ru.nsu.guzenkov.lab2.calculator.exeptions;

public class StackIsEmpty extends RuntimeException {
    public StackIsEmpty() {
        super("Stack is empty");
    }
}
