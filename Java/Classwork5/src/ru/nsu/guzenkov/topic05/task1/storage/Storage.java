package ru.nsu.guzenkov.topic05.task1.storage;

import java.util.ArrayDeque;
import java.util.Queue;
import java.util.Stack;

public class Storage <T> {
    private final Queue<T> storage;
    private final int capacity;
    private int count = 0;

    public Storage(int capacity) {
        this.storage = new ArrayDeque<>(capacity);
        this.capacity = capacity;
    }

    public synchronized void push(T value) throws InterruptedException {
        while (storage.size() >= capacity) {
            wait();
        }
        storage.add(value);
        ++count;
        notifyAll();
    }

    public synchronized T pop() throws InterruptedException {
        while (storage.isEmpty()) {
            wait();
        }
        T temp = storage.remove();
        notifyAll();
        return temp;
    }

    public synchronized void isEmpty() throws InterruptedException {
        while (!storage.isEmpty()) {
            wait();
        }
//        System.out.println("Empty");
//        notifyAll();
    }

    public int getCount() {
        return count;
    }
}
