package ru.nsu.guzenkov.topic05.task1;

import ru.nsu.guzenkov.topic05.task1.storage.Storage;

import java.util.Scanner;

public class Main {
    public static void main(String[] args) throws InterruptedException {
        int n, c, p, t;
        Scanner scanner = new Scanner(System.in);
        n = scanner.nextInt();
        c = scanner.nextInt();
        p = scanner.nextInt();
        t = scanner.nextInt();
        Storage<String> storage = new Storage<>(n);
        Producer[] producers = new Producer[p];
        Consumer[] consumers = new Consumer[c];
        StringCreater s = new StringCreater();
        for (int i = 0; i < p; ++i) {
            producers[i] = new Producer(i, s, storage);
            producers[i].start();
        }
        for (int i = 0; i < c; ++i) {
            consumers[i] = new Consumer(i, storage);
            consumers[i].start();
        }
        Thread.sleep(t * 1000L);
        for (Producer producer: producers) {
            producer.interrupt();
        }
        System.out.println("Производители завершены");
        storage.isEmpty();
        System.out.println("Склад пуст");
        for (Consumer consumer: consumers) {
            consumer.interrupt();
        }
        System.out.println("Потребители завершены");
        System.out.println("Товаров прошло: " + storage.getCount());
        for (int i = 0; i < p; ++i) {
            System.out.println("Производитель " + i + " произвел " + producers[i].getCount());
        }
        for (int i = 0; i < c; ++i) {
            System.out.println("Потребитель " + i + " забрал " + consumers[i].getCount());
        }
    }
}