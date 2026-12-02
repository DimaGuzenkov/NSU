package ru.nsu.guzenkov.lab4.client.chatclient.utils;

import java.nio.file.Path;

public class RequestContext {
    public enum Type { LOGIN, LIST, DOWNLOAD, NOWAIT }
    private final Type type;
    private final Path path;

    public RequestContext(Type type) {
        this(type, null);
    }

    public RequestContext(Type type, Path path) {
        this.path = path;
        this.type = type;
    }

    public Type getType() {
        return type;
    }

    public Path getPath() {
        return path;
    }
}
