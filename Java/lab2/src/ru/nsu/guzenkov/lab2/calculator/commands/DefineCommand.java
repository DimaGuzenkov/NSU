package ru.nsu.guzenkov.lab2.calculator.commands;

import ru.nsu.guzenkov.lab2.calculator.context.ExecutionContext;
import ru.nsu.guzenkov.lab2.calculator.exeptions.InvalidCountOfArguments;

public class DefineCommand implements Command {
    @Override
    public void execute(ExecutionContext context) {
        String[] args = context.getArguments();
        if (args.length != 2) {
            throw new InvalidCountOfArguments(2, args.length);
        }
        try {
            double value = Double.parseDouble(args[1]);
            context.setVariable(args[0], value);
        }
        catch (NumberFormatException e) {
            throw new NumberFormatException();
        }
    }
}
