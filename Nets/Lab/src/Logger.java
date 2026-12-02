import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

public class Logger {
    private final ScheduledExecutorService executor;
    private final Map<String, Speed> speeds = new ConcurrentHashMap<>();
    private static final long UPDATE_MS = 3000;
    private final List<String> clientsToDelete = new ArrayList<>();

    public Logger() {
        executor = Executors.newScheduledThreadPool(1);
        executor.scheduleAtFixedRate(this::print, UPDATE_MS, UPDATE_MS, TimeUnit.MILLISECONDS);
    }

    private void print() {
        if (speeds.isEmpty()) return;
        try {
            new ProcessBuilder("cmd", "/c", "cls").inheritIO().start().waitFor();
        } catch (Exception e) {

        }

        System.out.println("\n============Speed==============");
        for (var id: speeds.keySet()) {
            System.out.println(id + "\t" + speeds.get(id));
            speeds.get(id).restart();
        }
        System.out.println();
        for (var id: clientsToDelete) {
            speeds.remove(id);
        }
        clientsToDelete.clear();
    }

    public void updateSpeed(String id, long bytes) {
        if (speeds.containsKey(id))
            speeds.get(id).add(bytes);
    }

    public void addClient(String id, String fileName) {
        if (!speeds.containsKey(id))
            speeds.put(id, new Speed(fileName));
    }

    public void deleteClient(String id) {
        if (speeds.containsKey(id))
            clientsToDelete.add(id);
    }

    public void stop() {
        executor.shutdown();
    }

    private static class Speed {
        private long total = 0;
        private long instant = 0;
        private int count = 1;
        private final String fileName;

        public Speed(String fileName){
            this.fileName = fileName;
        }


        public void add(long bytes) {
            total += bytes;
            instant += bytes;
        }

        public void restart() {
            instant = 0;
            count++;
        }

        @Override
        public String toString() {
            return String.format("File: %s\ttotal=%s\tinstant=%s", fileName, formatBytes(total / count), formatBytes(instant));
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
    }
}


