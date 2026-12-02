package ru.nsu.guzenkov.topic05.task1;

public class StringCreater {
    private int id = 0;

    public synchronized String getString(int i) {
        return "p" + i + "_" + id++;
    }
}
