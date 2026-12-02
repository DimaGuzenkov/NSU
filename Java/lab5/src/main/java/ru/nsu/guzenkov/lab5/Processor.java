package ru.nsu.guzenkov.lab5;

import java.io.*;
import java.nio.MappedByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicBoolean;

public class Processor {
    private final Map<String, TickerStat> stats = new ConcurrentHashMap<>();
    private final ExecutorService executorService;
    private final ScheduledExecutorService scheduler = Executors.newScheduledThreadPool(1);
    private final String inputFile;
    private final String outputFile;
    private final int numThreads;
    private final AtomicBoolean isRunning = new AtomicBoolean(true);

    public Processor(String inputFile, String outputFile, int numThreads, int timer) {
        this.inputFile = inputFile;
        this.outputFile = outputFile;
        if (numThreads < 1) {
            throw new RuntimeException("Invalid thread count\n");
        }
        this.numThreads = numThreads;
        this.executorService = Executors.newFixedThreadPool(numThreads);

        scheduler.scheduleAtFixedRate(this::saveStats, timer, timer, TimeUnit.SECONDS);
    }

    public void start() throws IOException {
        try (FileChannel channel = FileChannel.open(Paths.get(inputFile), StandardOpenOption.READ)) {
            long fileSize = channel.size();
            long chunkSize = fileSize / numThreads;

            for (int i = 0; i < numThreads; i++) {
                long start = i * chunkSize;
                long end = (i == numThreads - 1) ? fileSize : start + chunkSize;

                int finalI = i;
                executorService.submit(() -> processChunk(start, end, finalI, chunkSize));
            }
        } finally {
            isRunning.set(false);
            executorService.shutdown();
            scheduler.shutdownNow();
        }
    }

    private void processChunk(long start, long end, int rank, long chunkSize) {
        try (FileChannel channel = FileChannel.open(Paths.get(inputFile), StandardOpenOption.READ)) {
            final long lookbackSize = Math.min(start, 32);
            final long mappingStart = start - lookbackSize;
            final long mappingSize = end - mappingStart;

            MappedByteBuffer buffer = channel.map(FileChannel.MapMode.READ_ONLY, mappingStart, mappingSize);
            int foundPos = -1;
            int bufferStart = (int)(start - mappingStart);
            for (int i = bufferStart - 1; i >= 0; i--) {
                if (buffer.get(i) == 0x0A) {
                    foundPos = i + 1;
                    break;
                }
            }

            if (foundPos != -1) {
                buffer.position(foundPos);
            } else {
                buffer.position(0);
            }

            byte[] bytes = new byte[buffer.remaining()];
            buffer.get(bytes);

            int newStart = 0;
            for (int i = 0; i < bytes.length; i++) {
                if (bytes[i] == '\n') {
                    String line = new String(bytes, newStart, i - newStart, StandardCharsets.UTF_8);
                    String[] parts = line.split(",");
                    if (parts.length != 3) continue;

                    long timestamp;
                    String ticker;
                    double price;
                    try {
                        timestamp = Long.parseLong(parts[0]);
                        ticker = parts[1];
                        price = Double.parseDouble(parts[2]);
                    } catch (NumberFormatException e) {
                        continue;
                    }

                    TickerStat stat = stats.computeIfAbsent(ticker, k -> new TickerStat());
                    stat.update(price, timestamp);
                    newStart = i + 1;
                }
            }

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void saveStats() {
        Map<String, TickerStat> snapshot = new HashMap<>();
        stats.forEach((ticker, stat) -> {
            synchronized (stat) {
                snapshot.put(ticker, new TickerStat(stat));
            }
        });

        List<String> sortedTickers = new ArrayList<>(snapshot.keySet());
        Collections.sort(sortedTickers);

        try {
            Files.deleteIfExists(Paths.get(outputFile));
        } catch (IOException e) {
            System.err.println("Cant clear old data in file, be attention");
        }

        try (FileOutputStream fos = new FileOutputStream(outputFile, true);
             BufferedWriter writer = new BufferedWriter(new OutputStreamWriter(fos, StandardCharsets.UTF_8))) {
            for (String ticker : sortedTickers) {
                TickerStat stat = snapshot.get(ticker);
                double avg = stat.getCount() == 0 ? 0 : stat.getSum() / stat.getCount();
                writer.write(String.format("TICKER: %s | AVG: %.2f | MIN: %.2f | MAX: %.2f | LAST: %.2f%n",
                        ticker, avg, stat.getMin(), stat.getMax(), stat.getLastPrice()));
            }
            writer.flush();
            fos.getFD().sync();
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public static void main(String[] args) {
        if (args.length != 4) {
            System.out.println("Usage: Processor <inputFile> <outputFile> <numThreads> <timer>");
            return;
        }

        String inputFile = args[0];
        String outputFile = args[1];
        int numThreads = Integer.parseInt(args[2]);
        int timer = Integer.parseInt(args[3]);

        long start = System.currentTimeMillis();
        Processor processor = new Processor(inputFile, outputFile, numThreads, timer);
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            processor.saveStats();
            long end = System.currentTimeMillis();
            System.out.printf("Total time: %dms\n", (end - start));
        }));
        try {
            processor.start();
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}
