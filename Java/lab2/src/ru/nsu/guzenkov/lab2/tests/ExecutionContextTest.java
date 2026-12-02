package ru.nsu.guzenkov.lab2.tests;

import ru.nsu.guzenkov.lab2.calculator.context.CalculatorExecutionContext;
import ru.nsu.guzenkov.lab2.calculator.context.ExecutionContext;
import ru.nsu.guzenkov.lab2.calculator.exeptions.StackIsEmpty;
import ru.nsu.guzenkov.lab2.calculator.exeptions.UnknownVariable;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ExecutionContextTest {
    private ExecutionContext ec;

    @BeforeEach
    void setUp() {
        ec = new CalculatorExecutionContext();
    }

    @Test
    void stackIsEmptyException() {
        assertThrows(StackIsEmpty.class, () -> ec.pop());
    }

    @Test
    void addToStack() {
        ec.push(5);
        assertEquals(5, ec.pop());
    }

    @Test
    void unknownVariableException() {
        assertThrows(UnknownVariable.class, () -> ec.getVariable("a"));
    }

    @Test
    void addVariable() {
        ec.setVariable("a", 5);
        assertEquals(5, ec.getVariable("a"));
    }

    @Test
    void setArguments() {
        String[] s = {"a", "b", "c"};
        ec.setArguments(s);
        assertArrayEquals(s, ec.getArguments());
    }
}