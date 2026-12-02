package ru.nsu.guzenkov.lab5.generator;

import java.io.BufferedOutputStream;
import java.io.FileOutputStream;
import java.io.IOException;

public class SyncingBufferedOutputStream extends BufferedOutputStream {
    private final FileOutputStream fos;

    public SyncingBufferedOutputStream(FileOutputStream fos) {
        super(fos);
        this.fos = fos;
    }

    @Override
    public synchronized void flush() throws IOException {
        super.flush();
        fos.getFD().sync();
    }
}
