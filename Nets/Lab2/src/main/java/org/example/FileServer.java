package org.example;

import java.io.*;
import java.net.*;
import java.nio.file.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;

public class FileServer {
    private final int port;
    private final Path uploadDir;
    private final AtomicInteger clientCounter = new AtomicInteger(0);
    private ServerSocket serverSocket;
    private volatile boolean running = true;

    public FileServer(int port) throws IOException {
        this.port = port;
        this.uploadDir = Paths.get("uploads").toAbsolutePath();
        Files.createDirectories(uploadDir);
    }

    public void start() throws IOException {
        serverSocket = new ServerSocket(port);
        System.out.println("Server started on port " + port);
        System.out.println("Upload directory: " + uploadDir);

        ExecutorService executor = Executors.newCachedThreadPool();

        while (running) {
            try {
                Socket clientSocket = serverSocket.accept();
                int clientId = clientCounter.incrementAndGet();
                System.out.println("Client " + clientId + " connected from " +
                        clientSocket.getInetAddress().getHostAddress());

                ClientHandler handler = new ClientHandler(clientSocket, clientId, uploadDir);
                executor.execute(handler);
            } catch (SocketException e) {
                if (running) {
                    System.err.println("Server socket error: " + e.getMessage());
                }
            }
        }

        executor.shutdown();
        try {
            if (!executor.awaitTermination(5, TimeUnit.SECONDS)) {
                executor.shutdownNow();
            }
        } catch (InterruptedException e) {
            executor.shutdownNow();
            Thread.currentThread().interrupt();
        }
    }

    public void stop() {
        running = false;
        try {
            if (serverSocket != null) {
                serverSocket.close();
            }
        } catch (IOException e) {
            System.err.println("Error stopping server: " + e.getMessage());
        }
    }

    public static void main(String[] args) {
        if (args.length != 1) {
            System.err.println("Usage: java FileServer <port>");
            System.exit(1);
        }

        try {
            int port = Integer.parseInt(args[0]);
            FileServer server = new FileServer(port);

            // Добавляем обработчик для graceful shutdown
            Runtime.getRuntime().addShutdownHook(new Thread(() -> {
                System.out.println("Shutting down server...");
                server.stop();
            }));

            server.start();
        } catch (NumberFormatException e) {
            System.err.println("Invalid port number: " + args[0]);
            System.exit(1);
        } catch (IOException e) {
            System.err.println("Server error: " + e.getMessage());
            System.exit(1);
        }
    }
}

class ClientHandler implements Runnable {
    private final Socket clientSocket;
    private final int clientId;
    private final Path uploadDir;
    private final long startTime;

    public ClientHandler(Socket clientSocket, int clientId, Path uploadDir) {
        this.clientSocket = clientSocket;
        this.clientId = clientId;
        this.uploadDir = uploadDir;
        this.startTime = System.currentTimeMillis();
    }

    @Override
    public void run() {
        DataInputStream dataInput = null;
        DataOutputStream dataOutput = null;
        FileOutputStream fileOutput = null;

        try {
            clientSocket.setSoTimeout(30000); // 30 секунд таймаут
            dataInput = new DataInputStream(clientSocket.getInputStream());
            dataOutput = new DataOutputStream(clientSocket.getOutputStream());

            // Чтение имени файла
            int fileNameLength = dataInput.readInt();
            if (fileNameLength <= 0 || fileNameLength > 4096) {
                throw new IOException("Invalid file name length: " + fileNameLength);
            }

            byte[] fileNameBytes = new byte[fileNameLength];
            dataInput.readFully(fileNameBytes);
            String fileName = new String(fileNameBytes, "UTF-8");

            // Безопасная обработка имени файла
            Path filePath = uploadDir.resolve(Paths.get(fileName).getFileName());
            if (!filePath.normalize().startsWith(uploadDir.normalize())) {
                throw new SecurityException("Invalid file path: " + fileName);
            }

            // Чтение размера файла
            long fileSize = dataInput.readLong();
            if (fileSize < 0 || fileSize > 1_099_511_627_776L) { // 1 TB в байтах
                throw new IOException("Invalid file size: " + fileSize);
            }

            System.out.printf("Client %d: Receiving file '%s' (%d bytes)%n",
                    clientId, fileName, fileSize);

            // Создание потоков для отслеживания скорости
            AtomicLong totalBytesRead = new AtomicLong(0);
            AtomicLong lastIntervalBytes = new AtomicLong(0);

            // Запуск потока для отслеживания скорости
            SpeedMonitor speedMonitor = new SpeedMonitor(clientId, totalBytesRead,
                    lastIntervalBytes, startTime);
            Thread monitorThread = new Thread(speedMonitor);
            monitorThread.start();

            // Прием файла
            fileOutput = new FileOutputStream(filePath.toFile());
            byte[] buffer = new byte[8192];
            long bytesReceived = 0;
            long lastUpdateTime = System.currentTimeMillis();

            while (bytesReceived < fileSize) {
                int toRead = (int) Math.min(buffer.length, fileSize - bytesReceived);
                int bytesRead = dataInput.read(buffer, 0, toRead);
                if (bytesRead == -1) {
                    throw new EOFException("Unexpected end of stream");
                }

                fileOutput.write(buffer, 0, bytesRead);
                bytesReceived += bytesRead;
                totalBytesRead.set(bytesReceived);

                // Обновление статистики для монитора скорости
                long currentTime = System.currentTimeMillis();
                if (currentTime - lastUpdateTime >= 100) { // Обновляем каждые 100мс
                    lastIntervalBytes.set(bytesReceived);
                    lastUpdateTime = currentTime;
                }
            }

            fileOutput.close();
            speedMonitor.stop();
            monitorThread.join(5000);

            // Проверка размера
            long actualSize = Files.size(filePath);
            boolean success = (actualSize == fileSize);

            if (success) {
                System.out.printf("Client %d: File received successfully. Size: %d bytes%n",
                        clientId, actualSize);
                dataOutput.writeByte(1); // Успех
            } else {
                System.err.printf("Client %d: Size mismatch! Expected: %d, Got: %d%n",
                        clientId, fileSize, actualSize);
                Files.deleteIfExists(filePath);
                dataOutput.writeByte(0); // Неудача
            }

        } catch (Exception e) {
            System.err.printf("Client %d: Error - %s%n", clientId, e.getMessage());
            try {
                if (dataOutput != null) {
                    dataOutput.writeByte(0); // Неудача
                }
            } catch (IOException ex) {
                System.err.printf("Client %d: Failed to send error response: %s%n",
                        clientId, ex.getMessage());
            }
        } finally {
            // Освобождение ресурсов
            closeQuietly(fileOutput);
            closeQuietly(dataInput);
            closeQuietly(dataOutput);
            closeQuietly(clientSocket);

            long duration = System.currentTimeMillis() - startTime;
            System.out.printf("Client %d: Connection closed after %d ms%n",
                    clientId, duration);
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
}

class SpeedMonitor implements Runnable {
    private final int clientId;
    private final AtomicLong totalBytesRead;
    private final AtomicLong lastIntervalBytes;
    private final long startTime;
    private volatile boolean running = true;
    private long lastTotalBytes = 0;

    public SpeedMonitor(int clientId, AtomicLong totalBytesRead,
                        AtomicLong lastIntervalBytes, long startTime) {
        this.clientId = clientId;
        this.totalBytesRead = totalBytesRead;
        this.lastIntervalBytes = lastIntervalBytes;
        this.startTime = startTime;
    }

    @Override
    public void run() {
        long lastPrintTime = System.currentTimeMillis();

        while (running) {
            try {
                Thread.sleep(3000); // Отчет каждые 3 секунды

                long currentTotal = totalBytesRead.get();
                long currentTime = System.currentTimeMillis();
                long elapsedTime = currentTime - startTime;

                if (elapsedTime > 0) {
                    // Мгновенная скорость (за последний интервал)
                    long instantBytes = currentTotal - lastTotalBytes;
                    double instantSpeed = (instantBytes * 1000.0) / 3000.0; // байт/сек

                    // Средняя скорость
                    double averageSpeed = (currentTotal * 1000.0) / elapsedTime;

                    // Форматированный вывод
                    String instantStr = formatSpeed(instantSpeed);
                    String averageStr = formatSpeed(averageSpeed);

                    System.out.printf("Client %d: Instant: %s/s, Average: %s/s, Total: %s%n",
                            clientId, instantStr, averageStr, formatBytes(currentTotal));

                    lastTotalBytes = currentTotal;
                    lastPrintTime = currentTime;
                }
            } catch (InterruptedException e) {
                break;
            }
        }

        // Финальный отчет
        long finalTotal = totalBytesRead.get();
        long totalTime = System.currentTimeMillis() - startTime;
        if (totalTime > 0 && finalTotal > 0) {
            double finalSpeed = (finalTotal * 1000.0) / totalTime;
            System.out.printf("Client %d: Final - %s in %d ms (%s/s average)%n",
                    clientId, formatBytes(finalTotal), totalTime, formatSpeed(finalSpeed));
        }
    }

    public void stop() {
        running = false;
    }

    private String formatSpeed(double bytesPerSecond) {
        if (bytesPerSecond >= 1024 * 1024 * 1024) {
            return String.format("%.2f GB", bytesPerSecond / (1024 * 1024 * 1024));
        } else if (bytesPerSecond >= 1024 * 1024) {
            return String.format("%.2f MB", bytesPerSecond / (1024 * 1024));
        } else if (bytesPerSecond >= 1024) {
            return String.format("%.2f KB", bytesPerSecond / 1024);
        } else {
            return String.format("%.0f bytes", bytesPerSecond);
        }
    }

    private String formatBytes(long bytes) {
        if (bytes >= 1024 * 1024 * 1024) {
            return String.format("%.2f GB", bytes / (1024.0 * 1024 * 1024));
        } else if (bytes >= 1024 * 1024) {
            return String.format("%.2f MB", bytes / (1024.0 * 1024));
        } else if (bytes >= 1024) {
            return String.format("%.2f KB", bytes / 1024.0);
        } else {
            return bytes + " bytes";
        }
    }
}