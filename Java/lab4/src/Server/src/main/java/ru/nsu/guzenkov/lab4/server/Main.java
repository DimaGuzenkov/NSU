package ru.nsu.guzenkov.lab4.server;

public class Main {
    public static void main(String[] args) {
        try (ChatServer server = new ChatServer(1234)) {
            server.start();
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }
}
