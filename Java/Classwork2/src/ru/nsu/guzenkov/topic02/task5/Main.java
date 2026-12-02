package ru.nsu.guzenkov.topic02.task5;

import ru.nsu.guzenkov.topic02.task5.cacheimage.CacheImage;
import ru.nsu.guzenkov.topic02.task5.cacheimage.Image;
import ru.nsu.guzenkov.topic02.task5.factory.RandomImageFactory;

import java.util.Scanner;
import java.util.concurrent.ThreadLocalRandom;

public class Main {
    public static void main(String[] args) {
        Scanner scanner = new Scanner(System.in);
        int n = scanner.nextInt();
        CacheImage cache = new CacheImage(n, new RandomImageFactory());
        int k = scanner.nextInt();
        for (int i = 0; i < k; i++) {
            int id = ThreadLocalRandom.current().nextInt(n);
            Image image = cache.getPicture(id);
            System.out.println(image.getId() + " " + image.getDataSum());
        }
    }
}