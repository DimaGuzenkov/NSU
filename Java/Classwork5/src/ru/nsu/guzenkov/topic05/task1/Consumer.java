package ru.nsu.guzenkov.topic05.task1;

import ru.nsu.guzenkov.topic05.task1.storage.Storage;

public class Consumer extends Thread {
    private final int id;
    private final Storage<String> storage;
    private int count = 0;

    public Consumer(int id, Storage<String> storage) {
        this.id = id;
        this.storage = storage;
    }

    @Override
    public void run() {
        while (!isInterrupted()) {
            try {
                String s = storage.pop();
                System.out.println("c" + id + " consumes " + s);
                ++count;
                sleep(1000);
            } catch (InterruptedException e) {
                break;
            }
        }
    }

    public int getCount() {
        return count;
    }
}
