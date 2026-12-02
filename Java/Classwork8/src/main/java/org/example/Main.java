package org.example;

import java.util.List;

public class Main {
    public static void main(String[] args) {
        if (args.length == 0) {
            System.out.println("Пожалуйста, укажите путь к директории в качестве аргумента.");
            return;
        }

        String directoryPath = args[0];
        try {
            List<String> files = FileLister.listAllFiles(directoryPath);
            System.out.println("Найдено файлов: " + files.size());
            System.out.println("Список файлов:");
            files.forEach(System.out::println);
        } catch (IllegalArgumentException e) {
            System.err.println("Ошибка: " + e.getMessage());
        }
    }
}