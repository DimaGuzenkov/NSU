package ru.nsu.guzenkov.topic05.task1;

import ru.nsu.guzenkov.topic05.task1.storage.Storage;

public class Producer extends Thread{
    private final int id;
    private final StringCreater sc;
    private final Storage<String> storage;
    private int count = 0;

    public Producer(int id, StringCreater sc, Storage<String> storage) {
        this.id = id;
        this.sc = sc;
        this.storage = storage;
    }

    @Override
    public void run() {
        while (!isInterrupted()) {
            String s = sc.getString(id);
            try {
                storage.push(s);
                ++count;
            } catch (InterruptedException e) {
                break;
            }
        }
    }

    public int getCount() {
        return count;
    }
}
