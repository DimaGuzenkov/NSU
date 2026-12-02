package ru.nsu.guzenkov.lab2.calculator;

import ru.nsu.guzenkov.lab2.calculator.commandparser.CommandParser;
import ru.nsu.guzenkov.lab2.calculator.commands.factory.CommandFactory;
import ru.nsu.guzenkov.lab2.calculator.commands.factory.Factory;
import ru.nsu.guzenkov.lab2.calculator.context.CalculatorExecutionContext;
import ru.nsu.guzenkov.lab2.calculator.context.ExecutionContext;

import java.io.FileInputStream;
import java.io.FileNotFoundException;

public class Main {
    public static void main(String[] args) {
        CommandParser parser;
        if (args.length == 0) {
            parser = new CommandParser(System.in);
        } else {
            try (InputStream is = new FileInputStream(args[0])) {
                parser = new CommandParser(is);
            }
            catch (FileNotFoundException e) {
                System.out.println("File " + args[0] + " not found");
                return;
            }
        }
        ExecutionContext context = new CalculatorExecutionContext();
        Factory factory = new CommandFactory();
        while (parser.parseLine()) {
            try {
                context.setArguments(parser.getArguments());
                factory.createCommand(parser.getCommandName()).execute(context);
            }
            catch (Exception e) {
                System.out.println(e.getMessage());
            }
        }
    }
}