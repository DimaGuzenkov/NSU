package ru.nsu.guzenkov.lab4.server.utils;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

public class MessageParser {
    public static Map<String, String> parse(String rawMessage) throws IOException {
        Map<String, String> fields = new HashMap<>();
        String[] lines = rawMessage.split("\n");
        String currentKey = null;
        StringBuilder currentValue = new StringBuilder();

        for (String line : lines) {
            if (line.isEmpty()) continue;
            if (line.startsWith("  ") && currentKey != null) {
                currentValue.append("\n").append(line.substring(2));
                continue;
            }
            if (currentKey != null) {
                fields.put(currentKey, currentValue.toString());
            }
            int colonIndex = line.indexOf(':');
            if (colonIndex == -1) {
                currentKey = null;
                continue;
            }
            currentKey = line.substring(0, colonIndex).trim().toLowerCase();
            currentValue = new StringBuilder(line.substring(colonIndex + 1).trim());
        }
        if (currentKey != null) {
            fields.put(currentKey, currentValue.toString());
        }
        return fields;
    }
}
