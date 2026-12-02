package ru.nsu.guzenkov.topic04.task6;

import ru.nsu.guzenkov.topic04.task6.complexnum.ComplexNumber;

import java.util.Comparator;

import static java.util.Comparator.naturalOrder;
import static java.util.Comparator.reverseOrder;

public enum Order {
    ASCENDING {
        @Override
        public Comparator<? super ComplexNumber<Double>> sort() {
            return naturalOrder();
        }
    }, DESCENDING {
        @Override
        public Comparator<? super ComplexNumber<Double>> sort() {
            return reverseOrder();
        }
    };

    public abstract Comparator<? super ComplexNumber<Double>> sort();
}
