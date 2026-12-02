package Modifier;

public class ArrayModifierImple implements ArrayModifier {
	
	protected ArrayModifierImple() {}
	
	@Override
	public int[] modify(int k, int[] arr) {
		int[] arr2 = new int[arr.length - 1];
		for (int i = 0, j = 0; i < arr.length; ++i) {
			if (i == k) continue;
			arr2[j++] = arr[i];
		}
		return arr2;
	}

}
