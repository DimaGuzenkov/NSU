package ru.nsu.guzenkov.lab4.server.utils;

import java.nio.file.Path;

public class FileInfo {
    private final String id;
    private final String name;
    private final long size;
    private final String mimeType;
    private final Path path;

    public FileInfo(String id, String name, long size, String mimeType, Path path) {
        this.id = id;
        this.name = name;
        this.size = size;
        this.mimeType = mimeType;
        this.path = path;
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public long getSize() {
        return size;
    }

    public String getMimeType() {
        return mimeType;
    }

    public Path getPath() {
        return path;
    }
}