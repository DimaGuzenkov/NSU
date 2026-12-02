package ru.nsu.guzenkov.lab2.calculator.commands;

import ru.nsu.guzenkov.lab2.calculator.context.ExecutionContext;

public class SQRTCommand implements Command {
    @Override
    public void execute(ExecutionContext context) {
        double v = context.pop();
        if (v < 0) {
            throw new ArithmeticException("Extracting the root from a negative number");
        }
        context.push(Math.sqrt(v));
    }
}
