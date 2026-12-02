package ru.nsu.guzenkov.lab2.calculator.commands;

import ru.nsu.guzenkov.lab2.calculator.context.ExecutionContext;

public class PrintCommand implements Command {
    @Override
    public void execute(ExecutionContext context) {
        System.out.println(context.peek());
    }
}
