package nsu;

import java.util.Arrays;
import java.util.Scanner;
import Modifier.Factory;

public class Main {
	public static void main(String[] args) {
		try (Scanner scanner = new Scanner(System.in)) {
			int n = scanner.nextInt();
			int k = scanner.nextInt();
			int[] arr = new int[n];
			for (int i = 0; i < n; i++) {
				arr[i] = (int) (Math.random() * 200 - 100);
			}
			int[] arr2 = Factory.createArrayModifier().modify(k, arr);
			System.out.println(Arrays.toString(arr));
			System.out.println(Arrays.toString(arr2));
		}
	}
}
