package ru.nsu.guzenkov.topic02.task5.factory;

import ru.nsu.guzenkov.topic02.task5.cacheimage.Image;

import java.util.concurrent.ThreadLocalRandom;

public class RandomImageFactory implements ImageFactory {
    @Override
    public Image createPicture(int id) {
        byte[] data = new byte[ThreadLocalRandom.current().nextInt(100, 1000)];
        ThreadLocalRandom.current().nextBytes(data);
        return new Image(id, data);
    }
}
