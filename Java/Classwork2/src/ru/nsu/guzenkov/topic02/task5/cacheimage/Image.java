package ru.nsu.guzenkov.topic02.task5.cacheimage;

public class Image {
    private final int id;
    private final byte[] data;

    public Image(int id, byte[] data) {
        this.id = id;
        this.data = data;
    }

    public int getId() {
        return id;
    }

    public int getDataSum() {
        int sum = 0;
        for (byte datum : data) {
            sum += datum;
        }
        return sum;
    }
}
