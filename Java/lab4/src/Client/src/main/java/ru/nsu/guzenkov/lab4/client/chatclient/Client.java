package ru.nsu.guzenkov.lab4.client.chatclient;

import ru.nsu.guzenkov.lab4.client.ui.ClientListener;

import java.io.File;
import java.nio.file.Path;

public interface Client {
    void setListener(ClientListener listener);
    void connect(String host, int port);
    void disconnect();
    void sendMessage(String message);
    void sendFile(File file);
    void downloadFile(String fileId, Path path);
    void login(String login, String password);
    void getUsers();
}