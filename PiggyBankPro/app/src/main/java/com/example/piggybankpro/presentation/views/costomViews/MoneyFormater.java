package com.example.piggybankpro.presentation.views.costomViews;

import java.text.NumberFormat;
import java.util.Locale;

public class MoneyFormater {
    private static final String DS = ",";
    private static final String GS = " ";
    private static final String DEFAULT_DS = ".";
    private static final String EMPTY = "";
    private static final String CURRENCY = "₽";
    static final String ALLOWED_CHARS = "1234567890,.";

    private static final NumberFormat format = NumberFormat.getInstance(Locale.FRANCE);

    public static String addCurrency(String text) {
        return text + GS + CURRENCY;
    }

    public static String cleanFormat(String text) {
        text = text.replace(DS, DEFAULT_DS).replace(GS, EMPTY).replace(CURRENCY, EMPTY);

        var pos = text.indexOf(DEFAULT_DS);
        if (pos != -1 && text.length() - pos > 3) {
            text = text.substring(0, pos + 3);
        }

        return text;
    }

    public static int calculateNewCursorPosition(String oldText, int oldCursorPos, String newText) {
        int digitsBefore = 0;
        for (int i = 0; i < oldCursorPos; i++) {
            if (ALLOWED_CHARS.indexOf(oldText.charAt(i)) != -1) {
                digitsBefore++;
            }
        }

        int newPos = 0;
        int digitsSeen = 0;
        while (newPos < newText.length() && digitsSeen < digitsBefore) {
            if (ALLOWED_CHARS.indexOf(newText.charAt(newPos)) != -1) {
                digitsSeen++;
            }
            newPos++;
        }

        if (digitsSeen < digitsBefore) {
            newPos = newText.length();
        }

        return newPos;
    }

    public static String formatAmount(String str) {
        str = str.replace(DEFAULT_DS, DS);
        var pos = str.indexOf(DS);
        if (pos == -1) {
            pos = str.length();
        }
        if (str.length() - pos > 3) {
            str = str.substring(0, pos + 3);
        }
        var stringBuilder = new StringBuilder(str);
        for (var i = pos - 3; i > 0; i -= 3) {
            stringBuilder.insert(i, GS);
        }
        return stringBuilder.toString();
    }

    public static String format(double amount) {
        return format.format(amount);
    }
}
