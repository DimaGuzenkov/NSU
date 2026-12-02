package ru.nsu.guzenkov.topic02.task5.cacheimage;

import ru.nsu.guzenkov.topic02.task5.factory.ImageFactory;

import java.util.*;

public class CacheImage {
    private final int capacity;
    private final Map<Integer, Image> pictures;
    private final Queue<Integer> idQueue;
    private final ImageFactory imageFactory;

    public CacheImage(int n, ImageFactory imageFactory) {
        pictures = new HashMap<>(n);
        idQueue = new LinkedList<>();
        this.imageFactory = imageFactory;
        this.capacity = n;
    }

    public Image getPicture(int id) {
        if (pictures.containsKey(id)) {
            return pictures.get(id);
        }
        if (pictures.size() == capacity) {
            idQueue.poll();
            pictures.remove(id);
        }
        idQueue.add(id);
        pictures.put(id, imageFactory.createPicture(id));
        return pictures.get(id);
    }
}
