package ru.nsu.guzenkov.lab2.calculator.commands;

import ru.nsu.guzenkov.lab2.calculator.context.ExecutionContext;

public interface Command {
    void execute(ExecutionContext context);
}
