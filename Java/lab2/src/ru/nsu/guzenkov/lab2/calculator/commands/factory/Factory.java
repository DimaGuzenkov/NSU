package ru.nsu.guzenkov.lab2.calculator.commands.factory;

import ru.nsu.guzenkov.lab2.calculator.commands.Command;

public interface Factory {
    Command createCommand(String command);
}
