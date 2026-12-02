//import java.io.*;
//import java.net.*;
//import java.nio.file.*;
//
//public class FileClient {
//    private final String filePath;
//    private final String serverHost;
//    private final int serverPort;
//
//    public FileClient(String filePath, String serverHost, int serverPort) {
//        this.filePath = filePath;
//        this.serverHost = serverHost;
//        this.serverPort = serverPort;
//    }
//
//    public boolean sendFile() {
//        Socket socket = null;
//        DataOutputStream dataOutput = null;
//        DataInputStream dataInput = null;
//        FileInputStream fileInput = null;
//
//        try {
//            socket = new Socket(serverHost, serverPort);
//            socket.setSoTimeout(30000);
//
//            dataOutput = new DataOutputStream(socket.getOutputStream());
//            dataInput = new DataInputStream(socket.getInputStream());
//
//            File file = new File(filePath);
//            if (!file.exists() || !file.isFile()) {
//                throw new FileNotFoundException("File not found: " + filePath);
//            }
//
//            long fileSize = file.length();
//            if (fileSize > 1_099_511_627_776L) {
//                throw new IOException("File too large: " + fileSize + " bytes");
//            }
//
//            String fileName = file.getName();
//            byte[] fileNameBytes = fileName.getBytes("UTF-8");
//
//            if (fileNameBytes.length > 4096) {
//                throw new IOException("File name too long: " + fileNameBytes.length + " bytes");
//            }
//
//            System.out.printf("Sending file: %s (%d bytes)%n", fileName, fileSize);
//
//            dataOutput.writeInt(fileNameBytes.length);
//            dataOutput.write(fileNameBytes);
//
//            dataOutput.writeLong(fileSize);
//
//            fileInput = new FileInputStream(file);
//            byte[] buffer = new byte[8192];
//            long totalSent = 0;
//            int bytesRead;
//
//            while ((bytesRead = fileInput.read(buffer)) != -1) {
//                dataOutput.write(buffer, 0, bytesRead);
//                totalSent += bytesRead;
//
//                if (fileSize > 0) {
//                    int percent = (int) ((totalSent * 100) / fileSize);
//                    System.out.printf("\rProgress: %d%% (%d/%d bytes)",
//                            percent, totalSent, fileSize);
//                }
//            }
//
//            System.out.println();
//            dataOutput.flush();
//
//            byte response = dataInput.readByte();
//            boolean success = (response == 1);
//
//            if (success) {
//                System.out.println("File transferred successfully!");
//            } else {
//                System.out.println("File transfer failed! Size mismatch or other error.");
//            }
//
//            return success;
//
//        } catch (Exception e) {
//            System.err.println("Error during file transfer: " + e.getMessage());
//            return false;
//        } finally {
//            // Освобождение ресурсов
//            closeQuietly(fileInput);
//            closeQuietly(dataOutput);
//            closeQuietly(dataInput);
//            closeQuietly(socket);
//        }
//    }
//
//    private void closeQuietly(Closeable closeable) {
//        if (closeable != null) {
//            try {
//                closeable.close();
//            } catch (IOException e) {
//                // Игнорируем ошибки при закрытии
//            }
//        }
//    }
//
//    private void closeQuietly(Socket socket) {
//        if (socket != null) {
//            try {
//                socket.close();
//            } catch (IOException e) {
//                // Игнорируем ошибки при закрытии
//            }
//        }
//    }
//
//    public static void main(String[] args) {
//        if (args.length != 3) {
//            System.err.println("Usage: java FileClient <file_path> <server_host> <server_port>");
//            System.exit(1);
//        }
//
//        try {
//            String filePath = args[0];
//            String serverHost = args[1];
//            int serverPort = Integer.parseInt(args[2]);
//
//            FileClient client = new FileClient(filePath, serverHost, serverPort);
//            boolean success = client.sendFile();
//
//            System.exit(success ? 0 : 1);
//        } catch (NumberFormatException e) {
//            System.err.println("Invalid port number: " + args[2]);
//            System.exit(1);
//        }
//    }
//}

import java.io.*;
import java.net.*;
import java.nio.file.*;

public class FileClient {
    private final String serverHost;
    private final int serverPort;
    private final Path filePath;
    private final int BUFFER_SIZE = 8192;
    private final int SUCCESS = 1;
    private final int ERROR = 0;

    public FileClient(String serverHost, int serverPort, String filePath) {
        this.serverHost = serverHost;
        this.serverPort = serverPort;
        this.filePath = Paths.get(filePath);
    }

    public boolean sendFile() {
        if (!Files.exists(filePath) || !Files.isRegularFile(filePath)) {
            System.err.println("Error: File not found: " + filePath);
            return false;
        }

        try (Socket socket = new Socket(serverHost, serverPort);
             DataOutputStream dos = new DataOutputStream(socket.getOutputStream());
             DataInputStream dis = new DataInputStream(socket.getInputStream());
             FileInputStream fis = new FileInputStream(filePath.toFile())) {

            String fileName = filePath.getFileName().toString();
            long fileSize = Files.size(filePath);

            byte[] fileNameBytes = fileName.getBytes("UTF-8");
            dos.writeInt(fileNameBytes.length);
            dos.write(fileNameBytes);
            dos.writeLong(fileSize);
            dos.flush();

            if (dis.readByte() == ERROR) {
                System.out.println("Invalid filename size");
                return false;
            }
            if (dis.readByte() == ERROR) {
                System.out.println("Invalid filename size");
                return false;
            }
            if (dis.readByte() == ERROR) {
                System.out.println("Invalid file size");
                return false;
            }

            byte[] buffer = new byte[BUFFER_SIZE];
            long totalSent = 0;
            int bytesRead;

            System.out.println("Sending file: " + fileName + " (" + formatBytes(fileSize) + ")");
            boolean success = true;

            while ((bytesRead = fis.read(buffer)) != -1) {
                dos.writeInt(bytesRead);
                dos.write(buffer, 0, bytesRead);
                dos.flush();
                totalSent += bytesRead;

                if (dis.readByte() == ERROR){
                    success = false;
                    break;
                }

                if (fileSize > 0) {
                    long progress = (totalSent * 100) / fileSize;
                    System.out.printf("\rProgress: %d%% (%s/%s)",
                            progress, formatBytes(totalSent), formatBytes(fileSize));
                }
            }

            System.out.println();

            if (success) {
                System.out.println("File transferred successfully!");
            } else {
                System.out.println("File transfer failed!");
            }

            return success;

        } catch (Exception e) {
            System.err.println("Error during file transfer: " + e.getMessage());
            return false;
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
            return bytes + " B";
        }
    }

    public static void main(String[] args) {
        if (args.length != 3) {
            System.err.println("Usage: java FileClient <server_host> <server_port> <file_path>");
            System.exit(1);
        }

        try {
            String serverHost = args[0];
            int serverPort = Integer.parseInt(args[1]);
            String filePath = args[2];

            FileClient client = new FileClient(serverHost, serverPort, filePath);
            boolean success = client.sendFile();

            System.exit(success ? 0 : 1);

        } catch (Exception e) {
            System.err.println("Client error: " + e.getMessage());
            System.exit(1);
        }
    }
}