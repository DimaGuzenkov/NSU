package ru.nsu.guzenkov.lab2.calculator.commands.factory;

import ru.nsu.guzenkov.lab2.calculator.commands.*;
import ru.nsu.guzenkov.lab2.calculator.exeptions.UnknownCommand;

public class CommandFactory implements Factory{
    @Override
    public Command createCommand(String command) {
        return switch (command) {
            case "+" -> new SumCommand();
            case "-" -> new MinusCommand();
            case "/" -> new DivCommand();
            case "*" -> new MullCommand();
            case "PRINT" -> new PrintCommand();
            case "DEFINE" -> new DefineCommand();
            case "SQRT" -> new SQRTCommand();
            case "POP" -> new PopCommand();
            case "PUSH" -> new PushCommand();
            case "#" -> new CommentCommand();
            default -> throw new UnknownCommand(command);
        };
    }
}
