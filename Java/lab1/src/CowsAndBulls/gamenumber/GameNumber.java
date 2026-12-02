package CowsAndBulls.gamenumber;

public class GameNumber {
    private final int[] num = {0,1,2,3,4,5,6,7,8,9};
    private final int count;

    public GameNumber(int count) {
        this.count = count;
        int index = (int)(Math.random() * 9);
        swap(0, index + 1);
        for (int i = 1; 0 < count - i; ++i) {
            index = (int)(Math.random() * (10 - i)) + i;
            swap(index, i);
        }
    }

//    public void print() {
//        for (int i = 0; i < count; i++) {
//            System.out.print(num[i]);
//        }
//        System.out.print("\n");
//    }

    private void swap(int i, int j) {
        int temp = num[i];
        num[i] = num[j];
        num[j] = temp;
    }

    public CBCount compare(int a) {
        int cows = 0;
        int bulls = 0;
        for (int i = 0; i < count; i++) {
            int n = a % 10;
            a = a / 10;
            for (int j = 0; j < count; j++) {
                if (n == num[j]) {
                    if (count - j - 1 == i) {
                        bulls++;
                    } else {
                        cows++;
                    }
                }
            }
        }
        return new CBCount(cows, bulls);
    }
}
