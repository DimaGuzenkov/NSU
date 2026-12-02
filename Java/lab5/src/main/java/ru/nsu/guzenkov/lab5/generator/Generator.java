package ru.nsu.guzenkov.lab5.generator;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Random;

public class Generator {
    private final List<String> names;

    public static void main(String[] args) throws IOException {
        if (args.length != 3) {
            System.out.println("Invalid usage");
            return;
        }
        new Generator(Integer.parseInt(args[1]), args[2]).start(args[0]);
    }

    private Generator(int namesCount, String sourcePath) {
        names = new ArrayList<>(namesCount);
        try (BufferedReader reader = new BufferedReader(new FileReader(sourcePath))) {
            for (int i = 0; i < namesCount; ++i) {
                String name = reader.readLine();
                if (name == null) break;
                names.add(name);
            }
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    private void start(String outName) throws IOException {
        long timestamp = System.currentTimeMillis();
        Random random = new Random(timestamp);
        try {
            Files.deleteIfExists(Paths.get(outName));
        } catch (IOException e) {
            System.err.println("Cant clear old data in file, be attention");
        }
        try (FileOutputStream fos = new FileOutputStream(outName, true);
             SyncingBufferedOutputStream writer = new SyncingBufferedOutputStream(fos)) {
            Runtime.getRuntime().addShutdownHook(new Thread(() -> {
                try {
                    writer.flush();
                } catch (IOException e) {
                    e.printStackTrace();
                }
            }));
            while (true) {
                String ticker = names.get(random.nextInt(names.size()));
                double price = random.nextDouble() * 1000;
                String line = String.format(Locale.US, "%d,%s,%.2f\n", timestamp, ticker, price);
                writer.write(line.getBytes());
                timestamp++;
            }
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }
}
