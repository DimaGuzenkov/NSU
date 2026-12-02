package ru.nsu.guzenkov.lab2.calculator.exeptions;

public class InvalidCountOfArguments extends RuntimeException {
    public InvalidCountOfArguments(int count1, int count2) {
        super("Invalid count of arguments: " + count1 + " expected, but " + count2 + " found");
    }
}
