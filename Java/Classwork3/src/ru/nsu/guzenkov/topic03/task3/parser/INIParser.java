package ru.nsu.guzenkov.topic03.task3.parser;

import java.io.InputStream;
import java.util.Scanner;

public class INIParser {
    private final Scanner scanner;
    private String var = null;

    public INIParser(InputStream inputStream) {
        scanner = new Scanner(inputStream);
    }

    public boolean readVar() {
        if (!scanner.hasNext()) {
            return false;
        }
        String[] line = scanner.nextLine().split("=");;
        if (line.length != 2) {
            throw new RuntimeException("invalid variable");
        }
        var = line[1];
        return true;
    }

    public String getVar() { return var; }
}
