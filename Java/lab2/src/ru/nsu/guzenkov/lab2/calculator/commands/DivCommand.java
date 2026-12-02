package ru.nsu.guzenkov.lab2.calculator.commands;

import ru.nsu.guzenkov.lab2.calculator.context.ExecutionContext;

public class DivCommand implements Command {
    @Override
    public void execute(ExecutionContext context) {
        double v1 = context.pop();
        double v2 = context.pop();
        if (v2 == 0) {
            throw new ArithmeticException("Division by zero");
        }
        context.push(v1 / v2);
    }
}
