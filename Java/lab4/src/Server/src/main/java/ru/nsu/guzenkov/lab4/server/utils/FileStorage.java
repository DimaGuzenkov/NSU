package ru.nsu.guzenkov.lab4.server.utils;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class FileStorage {
    private final Path storageDir;
    private final Map<String, FileInfo> files = new ConcurrentHashMap<>();
    private final Map<String, Set<String>> userFiles = new ConcurrentHashMap<>();

    public FileStorage(String dirName) {
        this.storageDir = Paths.get(dirName);
        initializeStorage();
    }

    private void initializeStorage() {
        try {
            Files.createDirectories(storageDir);
        } catch (IOException e) {
            throw new RuntimeException("Failed to initialize storage", e);
        }
    }

    public FileInfo store(String fileName, String mimeType, byte[] content, String user) throws IOException {
        String fileId = UUID.randomUUID().toString();
        Path filePath = storageDir.resolve(fileId);
        Files.write(filePath, content);

        FileInfo fileInfo = new FileInfo(
                fileId,
                fileName,
                content.length,
                mimeType,
                filePath
        );

        files.put(fileId, fileInfo);
        userFiles.computeIfAbsent(user, k -> ConcurrentHashMap.newKeySet()).add(fileId);

        return fileInfo;
    }

    public FileInfo get(String fileId) {
        return files.get(fileId);
    }

    public void cleanup() {
        files.values().forEach(file -> {
            try {
                Files.deleteIfExists(file.getPath());
            } catch (IOException e) {
                System.err.println("Failed to delete file: " + file.getId());
            }
        });
        files.clear();
        userFiles.clear();
    }
}
