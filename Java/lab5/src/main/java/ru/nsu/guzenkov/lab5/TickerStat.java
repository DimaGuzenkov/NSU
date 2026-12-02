package ru.nsu.guzenkov.lab5;

public class TickerStat {
    private double sum = 0;
    private int count = 0;
    private double min = Double.MAX_VALUE;
    private double max = Double.MIN_VALUE;
    private long lastTimestamp = -1;
    private double lastPrice = 0;

    public TickerStat() {}

    public TickerStat(TickerStat other) {
        this.sum = other.sum;
        this.count = other.count;
        this.min = other.min;
        this.max = other.max;
        this.lastTimestamp = other.lastTimestamp;
        this.lastPrice = other.lastPrice;
    }

    public synchronized void update(double price, long timestamp) {
        sum += price;
        count++;
        min = Math.min(min, price);
        max = Math.max(max, price);
        if (timestamp > lastTimestamp) {
            lastTimestamp = timestamp;
            lastPrice = price;
        }
    }

    public synchronized double getSum() { return sum; }
    public synchronized int getCount() { return count; }
    public synchronized double getMin() { return min; }
    public synchronized double getMax() { return max; }
    public synchronized double getLastPrice() { return lastPrice; }
}
