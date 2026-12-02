package ru.nsu.guzenkov.lab4.client;

import ru.nsu.guzenkov.lab4.client.chatclient.ChatClient;
import ru.nsu.guzenkov.lab4.client.chatclient.Client;
import ru.nsu.guzenkov.lab4.client.ui.WindowManager;

import javax.swing.*;

public class Main1 {
    public static void main(String[] argv) {
        try {
            Client client = new ChatClient();
            SwingUtilities.invokeLater(() -> new WindowManager(client));
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }
}
