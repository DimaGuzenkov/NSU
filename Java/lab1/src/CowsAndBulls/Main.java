package CowsAndBulls;

import CowsAndBulls.gamenumber.CBCount;
import CowsAndBulls.gamenumber.GameNumber;

import java.util.Scanner;

public class Main {
    public static void main(String[] args) {
//        System.out.print("Write the len of number: ");
        try (Scanner scanner = new Scanner(System.in)) {
            int count = 4;
            GameNumber num = new GameNumber(count);
//            num.print();
            int answer = scanner.nextInt();
            while (answer != 0) {
                CBCount e = num.compare(answer);
                if (e.bulls() == count) {
                    System.out.print("WIN!");
                    break;
                }
                System.out.println("Bulls: " + e.bulls() + " Cows: " + e.cows());
                answer = scanner.nextInt();
            }
        }
    }

}
