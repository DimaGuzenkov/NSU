package ru.nsu.guzenkov.lab4.client.ui;

import java.util.List;

public interface ClientListener {
    void onMessageReceived(String nick, String message);
    void onUsersUpdated(List<String> users);
    void onFileReceived(String userName, String fileName, String fileId, long size);
    void onError(String errorMessage);
    void onConnectionStatusChanged(boolean connected);
    void onUserLogin(String nickname);
    void onUserLogout(String nickname);
}
