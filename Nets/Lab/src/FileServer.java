import java.io.*;
import java.net.*;
import java.nio.file.*;
import java.util.concurrent.*;

public class FileServer {
    private final int port;
    private final Path uploadDir;
    private final ExecutorService executor;
    private volatile boolean running;
    private final Logger logger;
    private final long FILE_MAX_SIZE = 1L << 40;
    private final int FILENAME_MAX_SIZE = 1 << 13;
    private final int BUFFER_SIZE = 8192;
    private final int SUCCESS = 1;
    private final int ERROR = 0;

    public FileServer(int port) throws IOException {
        this.port = port;
        this.uploadDir = Paths.get("uploads").toAbsolutePath();
        Files.createDirectories(uploadDir);
        this.executor = Executors.newCachedThreadPool();
        this.running = true;
        logger = new Logger();
    }

    public void start() throws IOException {
        try (ServerSocket serverSocket = new ServerSocket(port)) {
            System.out.println("File Server started on port " + port);
            System.out.println("Upload directory: " + uploadDir);

            while (running) {
                Socket clientSocket = serverSocket.accept();
                executor.submit(new ClientHandler(clientSocket));
            }
        }
    }

    public void stop() {
        running = false;
        executor.shutdown();
        logger.stop();
    }

    private class ClientHandler implements Runnable {
        private final Socket clientSocket;
        private final String clientId;

        public ClientHandler(Socket socket) {
            this.clientSocket = socket;
            this.clientId = socket.getInetAddress().getHostAddress() + ":" + socket.getPort();
        }

        @Override
        public void run() {
            try (clientSocket;
                 DataInputStream dis = new DataInputStream(clientSocket.getInputStream());
                 DataOutputStream dos = new DataOutputStream(clientSocket.getOutputStream())) {

                int fileNameLength = dis.readInt();
                if (fileNameLength <= 0 || fileNameLength > FILENAME_MAX_SIZE) {
                    dos.writeByte(ERROR);
                    return;
                } else dos.writeByte(SUCCESS);
                dos.flush();

                byte[] fileNameBytes = new byte[fileNameLength];
                dis.readFully(fileNameBytes);
                String fileName = new String(fileNameBytes, "UTF-8");

                long fileSize = dis.readLong();
                if (fileSize < 0 || fileSize > FILE_MAX_SIZE) {
                    dos.writeByte(ERROR);
                    return;
                } else dos.writeByte(SUCCESS);
                dos.flush();

                Path filePath = uploadDir.resolve(Paths.get(fileName).getFileName());
                if (!filePath.normalize().startsWith(uploadDir)) {
                    dos.writeByte(ERROR);
                    return;
                } else dos.writeByte(SUCCESS);
                dos.flush();

                System.out.println("[" + clientId + "] Receiving file: " + fileName + " (" + fileSize + " bytes)");

                Files.createDirectories(filePath.getParent());

                logger.addClient(clientId, fileName);

                try (FileOutputStream fos = new FileOutputStream(filePath.toFile())) {
                    byte[] buffer = new byte[BUFFER_SIZE];
                    long totalRead = 0;

                    while (totalRead < fileSize) {
                        int bytesToRead = dis.readInt();
                        int bytesRead = dis.read(buffer, 0, bytesToRead);
                        if (bytesRead == -1 || bytesRead != bytesToRead){
                            dos.writeByte(ERROR);
                            dos.flush();
                            break;
                        }

                        fos.write(buffer, 0, bytesRead);
                        totalRead += bytesRead;

                        logger.updateSpeed(clientId, bytesRead);
                        dos.writeByte(SUCCESS);
                        dos.flush();
                    }

                    logger.deleteClient(clientId);

                    boolean success = (totalRead == fileSize);

                    if (success) {
                        System.out.println("[" + clientId + "] File received successfully: " + filePath);
                    } else {
                        System.out.println("[" + clientId + "] File transfer failed: expected " +
                                fileSize + " bytes, received " + totalRead);
                        Files.deleteIfExists(filePath);
                    }

                } catch (IOException e) {
                    logger.deleteClient(clientId);
                    dos.writeByte(ERROR);
                    System.err.println("[" + clientId + "] Error receiving file: " + e.getMessage());
                    Files.deleteIfExists(filePath);
                }

            } catch (Exception e) {
                logger.deleteClient(clientId);
                System.err.println("[" + clientId + "] Client handling error: " + e.getMessage());
            }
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

            Runtime.getRuntime().addShutdownHook(new Thread(() -> {
                System.out.println("\nShutting down server...");
                server.stop();
            }));

            server.start();
        } catch (Exception e) {
            System.err.println("Server error: " + e.getMessage());
            e.printStackTrace();
        }
    }
}