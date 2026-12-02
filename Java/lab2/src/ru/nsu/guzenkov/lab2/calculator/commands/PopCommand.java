package ru.nsu.guzenkov.lab2.calculator.commands;

import ru.nsu.guzenkov.lab2.calculator.context.ExecutionContext;

public class PopCommand implements Command {
    @Override
    public void execute(ExecutionContext context) {
        context.pop();
    }
}
