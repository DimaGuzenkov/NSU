package ru.nsu.guzenkov.lab4.server;

import ru.nsu.guzenkov.lab4.server.utils.FileInfo;
import ru.nsu.guzenkov.lab4.server.utils.MessageParser;
import ru.nsu.guzenkov.lab4.server.utils.PasswordHasher;

import java.io.*;
import java.net.Socket;
import java.nio.file.Files;
import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

public class ClientHandler implements Runnable {
    private final Socket socket;
    private PrintWriter out;
    private String nickname;
    private final ChatServer server;


    ClientHandler(Socket socket, ChatServer server) {
        this.socket = socket;
        this.server = server;
    }

    @Override
    public void run() {
        try (BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()))) {
            out = new PrintWriter(socket.getOutputStream(), true);
            String line;
            StringBuilder out = new StringBuilder();
            while ((line = in.readLine()) != null) {
                if (line.isEmpty()) {
                    processCommand(MessageParser.parse(out.toString()));
                    out.setLength(0);
                } else {
                    out.append(line).append("\n");
                }
            }
        } catch (IOException ignored) {
        } finally {
            disconnect();
        }
    }

    private void processCommand(Map<String, String> fields) {
        if (!fields.containsKey("command")) return;
        switch (fields.get("command")) {
            case "list": sendUserList(); break;
            case "message": handleMessage(fields.get("message")); break;
            case "login": handleNick(fields.get("name"), fields.get("password")); break;
            case "logout": disconnect(); break;
            case "upload": saveFile(fields); break;
            case "download": sendFile(fields); break;
        }
    }

    private void saveFile(Map<String, String> fields) {
        try {
            FileInfo fileInfo = server.getStorage().store(
                    fields.get("name"),
                    fields.get("mimetype"),
                    Base64.getDecoder().decode(fields.get("content")),
                    nickname
            );

            sendMessage("Status: success\nFileId: %s\n", fileInfo.getId());

            server.broadcast(
                    "Event: file\nFileId: %s\nFrom: %s\nName: %s\nSize: %s\nMimeType: %s\n",
                    fileInfo.getId(),
                    nickname,
                    fileInfo.getName(),
                    fileInfo.getSize(),
                    fileInfo.getMimeType()
            );
        } catch (IOException e) {
            sendError("File upload failed: " + e.getMessage());
        }
    }

    private void sendFile(Map<String, String> fields) {
        String fileId = fields.get("fileid");
        FileInfo fileInfo = server.getStorage().get(fileId);
        if (fileInfo != null) {
            try {
                byte[] content = Files.readAllBytes(fileInfo.getPath());
                String encodedContent = Base64.getEncoder().encodeToString(content);

                sendMessage(
                        "Status: success\nFileId: %s\nName: %s\nMimeType: %s\nEncoding: base64\nContent: %s\n",
                        fileId,
                        fileInfo.getName(),
                        fileInfo.getMimeType(),
                        encodedContent
                );
            } catch (IOException e) {
                sendError("File download failed: " + e.getMessage());
            }
        } else {
            sendError("File not found");
        }
    }

    private void sendError(String message) {
        sendMessage("Status: error\nMessage: %s\n", message);
    }

    private void handleNick(String nick, String pswd) {
        if (server.getPasswords().containsKey(nick)) {
            if (!PasswordHasher.verifyPassword(pswd, server.getPasswords().get(nick))) {
                sendError("Invalid password");
                return;
            }
        } else {
            server.getPasswords().put(nick, PasswordHasher.hashPassword(pswd));
        }
        this.nickname = nick;
        sendMessage("Status: success\n");
        server.sendHistory(this);
        server.broadcast("Event: userlogin\nUserName: %s\n", nick);
    }

    private void handleMessage(String message) {
        server.broadcast("Event: message\nFrom: %s\nMessage: %s\n", nickname, message);
    }

    private void sendUserList() {
        List<String> userNames = server.getClients().stream()
                .map(c -> c.nickname)
                .filter(Objects::nonNull)
                .toList();

        sendMessage("Status: success\nUserCount: %s\n%s\n", userNames.size(),
                    IntStream.range(0, userNames.size())
                        .mapToObj(i -> "UserName" + (i+1) + ": " + userNames.get(i))
                        .collect(Collectors.joining("\n")));
    }
    
    public synchronized void sendMessage(String format, Object... args) {
        if (out != null) {
            out.printf(format, args);
            out.println();
        }
    }

    private void disconnect() {
        try {
            if (socket.isClosed()) return;
            out.close();
            socket.close();
            server.getClients().remove(this);
            server.broadcast("Event: userlogout\nUserName: %s\n", nickname);
        } catch (IOException ignored) {
        }
    }
}
