package ru.nsu.guzenkov.lab4.server.utils;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

public class PasswordHasher {
    private static final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();

    public static String hashPassword(String rawPassword) {
        return encoder.encode(rawPassword);
    }

    public static boolean verifyPassword(String rawPassword, String hashedPassword) {
        if (hashedPassword == null || rawPassword == null) return false;
        return encoder.matches(rawPassword, hashedPassword);
    }
}
