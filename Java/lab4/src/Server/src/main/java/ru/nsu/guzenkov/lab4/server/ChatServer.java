package ru.nsu.guzenkov.lab4.server;

import ru.nsu.guzenkov.lab4.server.utils.FileStorage;

import java.net.*;
import java.io.*;
import java.util.*;
import java.util.concurrent.*;

public class ChatServer implements AutoCloseable {
    private final int port;
    private final List<ClientHandler> clients = new CopyOnWriteArrayList<>();
    private final List<String> messageHistory = new ArrayList<>();
    private final Map<String, String> passwords = new ConcurrentHashMap<>();
    private final FileStorage storage = new FileStorage("files");

    public ChatServer(int port) {
        this.port = port;
    }

    public void start() {
        try (ServerSocket serverSocket = new ServerSocket(port)) {
            log("Server started on port " + port);

            ExecutorService pool = Executors.newCachedThreadPool();
            while (true) {
                Socket clientSocket = serverSocket.accept();
                ClientHandler client = new ClientHandler(clientSocket, this);
                clients.add(client);
                pool.execute(client);
            }
        } catch (IOException e) {
            log("Server error: " + e.getMessage());
        }
    }

    private void log(String message) {
        System.out.println("[LOG] " + message);
    }

    public List<ClientHandler> getClients() {
        return clients;
    }

    public Map<String, String> getPasswords() {
        return passwords;
    }

    public FileStorage getStorage() {
        return storage;
    }

    public synchronized void broadcast(String format, Object... args) {
        clients.forEach(client -> client.sendMessage(format, args));
        addToHistory(String.format(format, args));
    }

    private void addToHistory(String message) {
        messageHistory.add(message);
        if (messageHistory.size() > 100) {
            messageHistory.remove(0);
        }
    }

    public void sendHistory(ClientHandler newClient) {
        messageHistory.forEach(newClient::sendMessage);
    }

    @Override
    public void close() {
        storage.cleanup();
    }
}
