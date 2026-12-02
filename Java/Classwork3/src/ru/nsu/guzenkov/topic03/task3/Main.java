package ru.nsu.guzenkov.topic03.task3;

import ru.nsu.guzenkov.topic03.task3.parser.INIParser;

import java.io.FileInputStream;
import java.io.FileNotFoundException;

public class Main {
    public static void main(String[] args) {
        if (args.length == 0) {
            System.out.println("Usage: java Main <file>");
            return;
        }

        try {
            INIParser parser = new INIParser(new FileInputStream(args[0]));
            int sum = 0;
            while (parser.readVar()) {
                try {
                    sum += Integer.parseInt(parser.getVar());
                } catch (NumberFormatException e) {}
            }
            System.out.println(sum);
        } catch (FileNotFoundException | RuntimeException e) {
            System.out.println(e.getMessage());
        }

    }
}