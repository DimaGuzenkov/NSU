package ru.nsu.guzenkov.lab2.calculator.commands;

import ru.nsu.guzenkov.lab2.calculator.context.ExecutionContext;
import ru.nsu.guzenkov.lab2.calculator.exeptions.InvalidCountOfArguments;

public class PushCommand implements Command {
    @Override
    public void execute(ExecutionContext context) {
        String[] args = context.getArguments();
        if (args.length != 1) {
            throw new InvalidCountOfArguments(1, args.length);
        }
        try {
            double value = Double.parseDouble(args[0]);
            context.push(value);
        } catch (NumberFormatException e) {
            context.push(context.getVariable(args[0]));
        }
    }
}
