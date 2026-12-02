package org.example;

import java.io.*;
import java.net.*;
import java.nio.file.*;

public class FileClient {
    private final String filePath;
    private final String serverHost;
    private final int serverPort;

    public FileClient(String filePath, String serverHost, int serverPort) {
        this.filePath = filePath;
        this.serverHost = serverHost;
        this.serverPort = serverPort;
    }

    public boolean sendFile() {
        Socket socket = null;
        DataOutputStream dataOutput = null;
        DataInputStream dataInput = null;
        FileInputStream fileInput = null;

        try {
            // Подключение к серверу
            socket = new Socket(serverHost, serverPort);
            socket.setSoTimeout(30000); // 30 секунд таймаут

            dataOutput = new DataOutputStream(socket.getOutputStream());
            dataInput = new DataInputStream(socket.getInputStream());

            // Проверка существования файла
            File file = new File(filePath);
            if (!file.exists() || !file.isFile()) {
                throw new FileNotFoundException("File not found: " + filePath);
            }

            long fileSize = file.length();
            if (fileSize > 1_099_511_627_776L) { // 1 TB
                throw new IOException("File too large: " + fileSize + " bytes");
            }

            String fileName = file.getName();
            byte[] fileNameBytes = fileName.getBytes("UTF-8");

            if (fileNameBytes.length > 4096) {
                throw new IOException("File name too long: " + fileNameBytes.length + " bytes");
            }

            System.out.printf("Sending file: %s (%d bytes)%n", fileName, fileSize);

            // Отправка имени файла
            dataOutput.writeInt(fileNameBytes.length);
            dataOutput.write(fileNameBytes);

            // Отправка размера файла
            dataOutput.writeLong(fileSize);

            // Отправка содержимого файла
            fileInput = new FileInputStream(file);
            byte[] buffer = new byte[8192];
            long totalSent = 0;
            int bytesRead;

            while ((bytesRead = fileInput.read(buffer)) != -1) {
                dataOutput.write(buffer, 0, bytesRead);
                totalSent += bytesRead;

                // Прогресс (опционально)
                if (fileSize > 0) {
                    int percent = (int) ((totalSent * 100) / fileSize);
                    System.out.printf("\rProgress: %d%% (%d/%d bytes)",
                            percent, totalSent, fileSize);
                }
            }

            System.out.println(); // Новая строка после прогресса
            dataOutput.flush();

            // Получение подтверждения от сервера
            byte response = dataInput.readByte();
            boolean success = (response == 1);

            if (success) {
                System.out.println("File transferred successfully!");
            } else {
                System.out.println("File transfer failed! Size mismatch or other error.");
            }

            return success;

        } catch (Exception e) {
            System.err.println("Error during file transfer: " + e.getMessage());
            return false;
        } finally {
            // Освобождение ресурсов
            closeQuietly(fileInput);
            closeQuietly(dataOutput);
            closeQuietly(dataInput);
            closeQuietly(socket);
        }
    }

    private void closeQuietly(Closeable closeable) {
        if (closeable != null) {
            try {
                closeable.close();
            } catch (IOException e) {
                // Игнорируем ошибки при закрытии
            }
        }
    }

    private void closeQuietly(Socket socket) {
        if (socket != null) {
            try {
                socket.close();
            } catch (IOException e) {
                // Игнорируем ошибки при закрытии
            }
        }
    }

    public static void main(String[] args) {
        if (args.length != 3) {
            System.err.println("Usage: java FileClient <file_path> <server_host> <server_port>");
            System.exit(1);
        }

        try {
            String filePath = args[0];
            String serverHost = args[1];
            int serverPort = Integer.parseInt(args[2]);

            FileClient client = new FileClient(filePath, serverHost, serverPort);
            boolean success = client.sendFile();

            System.exit(success ? 0 : 1);
        } catch (NumberFormatException e) {
            System.err.println("Invalid port number: " + args[2]);
            System.exit(1);
        }
    }
}