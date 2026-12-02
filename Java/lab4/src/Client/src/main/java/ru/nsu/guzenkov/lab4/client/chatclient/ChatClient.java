package ru.nsu.guzenkov.lab4.client.chatclient;

import ru.nsu.guzenkov.lab4.client.ui.ClientListener;
import ru.nsu.guzenkov.lab4.client.chatclient.utils.MessageParser;
import ru.nsu.guzenkov.lab4.client.chatclient.utils.RequestContext;

import java.io.*;
import java.net.Socket;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.concurrent.LinkedBlockingDeque;

import static ru.nsu.guzenkov.lab4.client.chatclient.utils.RequestContext.Type.*;

public class ChatClient implements Client {
    private Socket socket;
    private PrintWriter out;
    private final Queue<RequestContext> waitings = new LinkedBlockingDeque<>();
    private ClientListener listener;
    private Thread serverListener;

    @Override
    public void setListener(ClientListener listener) {
        this.listener = listener;
    }

    @Override
    public void connect(String host, int port) {
        try {
            socket = new Socket(host, port);
            out = new PrintWriter(socket.getOutputStream(), true);
            serverListener = new Thread(this::readResponses);
            serverListener.start();
        } catch (IOException e) {
            disconnect();
            listener.onError("Connection error: " + e.getMessage());
        }
    }

    private void readResponses() {
        try (BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()))) {
            StringBuilder message = new StringBuilder();
            String line;
            while ((line = in.readLine()) != null) {
                if (line.isEmpty()) {
                    processMessage(MessageParser.parse(message.toString()));
                    message.setLength(0);
                } else {
                    message.append(line).append("\n");
                }
            }
        } catch (IOException e) {
            disconnect();
            listener.onError("Connection lost: " + e.getMessage());
        }
    }

    private void processMessage(Map<String, String> fields) throws IOException {
        if (fields.containsKey("event")) {
            processEvent(fields);
        } else if (fields.containsKey("status")){
            processStatus(fields);
        }
    }

    private void processEvent(Map<String, String> fields) {
        switch (fields.get("event")) {
            case "message":
                listener.onMessageReceived(fields.get("from"), fields.get("message"));
                break;
            case "userlogin":
                listener.onUserLogin(fields.get("username"));
                break;
            case "userlogout":
                listener.onUserLogout(fields.get("username"));
                break;
            case "file":
                listener.onFileReceived(fields.get("from"),
                                        fields.get("name"),
                                        fields.get("fileid"),
                                        Long.parseLong(fields.get("size")));
        }
    }

    private void processStatus(Map<String, String> fields) throws IOException {
        if (fields.get("status").equals("error")) {
            listener.onError(fields.get("message"));
        } else {
            RequestContext context = waitings.poll();
            if (context == null) return;
            switch (context.getType()) {
                case DOWNLOAD: saveFile(context.getPath(), fields.get("name"), Base64.getDecoder().decode(fields.get("content"))); break;
                case LOGIN: listener.onConnectionStatusChanged(true); break;
                case LIST: listener.onUsersUpdated(processUsers(fields));
                case NOWAIT:
            }
        }
    }

    private List<String> processUsers(Map<String, String> fields) {
        List<String> users = new ArrayList<>();
        for (String key: fields.keySet()) {
            if (key.equals("status") || key.equals("usercount")) continue;
            users.add(key);
        }
        return users;
    }

    @Override
    public void disconnect() {
        try {
            if (serverListener != null) {
                serverListener.interrupt();
            }
            if (out != null) {
                out.println("Command: logout\n");
                out.close();
            }
            if (socket != null && !socket.isClosed()) {
                socket.close();
            }
        } catch (IOException e) {
        }
        listener.onConnectionStatusChanged(false);
    }

    @Override
    public void sendMessage(String message) {
        sendCommand("Command: message\nMessage: %s\n", message);
        waitings.add(new RequestContext(NOWAIT));
    }

    private void sendCommand(String format, Object... args) {
        if (out != null) {
            out.printf(format, args);
            out.println();
        }
    }

    @Override
    public void sendFile(File file) {
        try {
            byte[] fileContent = Files.readAllBytes(file.toPath());
            String mimeType = Files.probeContentType(file.toPath());
            if(mimeType == null) {
                mimeType = "application/octet-stream";
            }
            String encodedContent = Base64.getEncoder().encodeToString(fileContent);
            String command = String.format(
                    "Command: upload\n" +
                    "Name: %s\n" +
                    "MimeType: %s\n" +
                    "Encoding: base64\n" +
                    "Content: %s\n\n",
                    file.getName(),
                    mimeType,
                    encodedContent
            );

            sendCommand(command);
            waitings.add(new RequestContext(NOWAIT));
        } catch (IOException e) {
            listener.onError("File send error: " + e.getMessage());
        }
    }

    @Override
    public void downloadFile(String fileId, Path path) {
        sendCommand("Command: download\nFileId: %s\n", fileId);
        waitings.add(new RequestContext(DOWNLOAD, path));
    }

    @Override
    public void login(String login, String password) {
        sendCommand("Command: login\nName: %s\nPassword: %s\n", login, password);
        waitings.add(new RequestContext(LOGIN));
    }

    @Override
    public void getUsers() {
        sendCommand("Command: list\n");
        waitings.add(new RequestContext(LIST));
    }

    private void saveFile(Path path, String filename, byte[] content) throws IOException {
        if (path == null) return;
        Path filePath = path.resolve(filename);
        Files.write(filePath, content);
    }
}
