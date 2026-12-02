package ru.nsu.guzenkov.lab2.calculator.commandparser;

import java.io.InputStream;
import java.util.NoSuchElementException;
import java.util.Scanner;

public class CommandParser {
    private final Scanner in;
    private String commandName;
    private String[] arguments;

    public CommandParser(InputStream in) {
        this.in = new Scanner(in);
    }

    public boolean parseLine() {
        try {
            String line = in.nextLine();
            String[] tokens = line.split("\\s+");
            commandName = tokens[0];
            if (tokens.length > 1) {
                arguments = new String[tokens.length - 1];
                System.arraycopy(tokens, 1, arguments, 0, arguments.length);
            }
            return true;
        }
        catch (NoSuchElementException e) {
            return false;
        }
    }

    public String getCommandName() {
        return commandName;
    }

    public String[] getArguments() {
        return arguments;
    }
}
