package ru.nsu.guzenkov.topic04.task6;

import ru.nsu.guzenkov.topic04.task6.complexnum.ComplexNumber;

import java.util.*;

import static java.util.Comparator.*;

public class Main {
    public static void main(String[] args) {
        Scanner scanner = new Scanner(System.in);
        Random random = new Random();

        int count = 3 + random.nextInt(8);
        List<ComplexNumber<Double>> numbers = new ArrayList<>();

        for (int i = 0; i < count; i++) {
            numbers.add(new ComplexNumber<>(
                    random.nextDouble() * 10 - 5,
                    random.nextDouble() * 10 - 5
            ));
        }

        System.out.println("\nВыберите режим сортировки (1 - по возрастанию модуля, 2 - по убыванию модуля):");
        int modeInput = scanner.nextInt();
        Order mode = modeInput == 1 ? Order.ASCENDING : Order.DESCENDING;
        numbers.sort(mode.sort());

        System.out.println("\nКомплексные числа в выбранном порядке:");
        numbers.forEach(n -> System.out.printf("%s (модуль: %.2f)%n", n, n.mod()));
    }
}
