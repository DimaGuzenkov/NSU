package ru.nsu.guzenkov.lab2.tests;

import ru.nsu.guzenkov.lab2.calculator.commandparser.CommandParser;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.InputStream;

import static org.junit.jupiter.api.Assertions.*;

class CommandParserTest {
    CommandParser parser;
    @BeforeEach
    void setUp() {
        String input = "aa bb cc\n";
        InputStream in = new ByteArrayInputStream(input.getBytes());
        parser = new CommandParser(in);
    }

    @Test
    void parseLine() {
        assertTrue(parser.parseLine());
    }

    @Test
    void parseCommand() {
        parser.parseLine();
        assertEquals("aa", parser.getCommandName());
    }

    @Test
    void parseArguments() {
        parser.parseLine();
        assertArrayEquals(new String[]{"bb", "cc"}, parser.getArguments());
    }

    @Test
    void endOfFile() {
        parser.parseLine();
        assertFalse(parser.parseLine());
    }
}