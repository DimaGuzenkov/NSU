package org.example;

import com.google.common.io.Files;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

public class FileLister {
    public static List<String> listAllFiles(String directoryPath) {
        List<String> filePaths = new ArrayList<>();
        File directory = new File(directoryPath);

        if (!directory.exists() || !directory.isDirectory()) {
            throw new IllegalArgumentException("Указанный путь не является директорией или не существует: " + directoryPath);
        }

        Files.fileTraverser().breadthFirst(directory).forEach(file -> {
            if (file.isFile()) {
                filePaths.add(file.getAbsolutePath());
            }
        });

        return filePaths;
    }
}
