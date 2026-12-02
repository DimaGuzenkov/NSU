package ru.nsu.guzenkov.topic02.task5.factory;

import ru.nsu.guzenkov.topic02.task5.cacheimage.Image;

public interface ImageFactory {
    Image createPicture(int id);
}
