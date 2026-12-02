package ru.nsu.guzenkov.topic04.task6.complexnum;

public class ComplexNumber <T extends Number> implements Comparable<ComplexNumber<T>> {
    private final T real;
    private final T imag;

    public ComplexNumber(T real, T imag) {
        this.real = real;
        this.imag = imag;
    }

    public double mod() {
        return Math.sqrt(real.doubleValue() * real.doubleValue() +
                imag.doubleValue() * imag.doubleValue());
    }

    public String toString() {
        return String.format("%.2f %s %.2fi",
                real.doubleValue(),
                imag.doubleValue() >= 0 ? "+" : "-",
                Math.abs(imag.doubleValue()));
    }

    @Override
    public int compareTo(ComplexNumber<T> other) {
        return Double.compare(mod(), other.mod());
    }
}
