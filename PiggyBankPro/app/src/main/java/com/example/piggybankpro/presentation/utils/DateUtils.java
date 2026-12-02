package com.example.piggybankpro.presentation.utils;

import java.util.Calendar;
import java.util.Date;

public class DateUtils {
    public static final int PERIOD_DAILY = 0;
    public static final int PERIOD_WEEKLY = 1;
    public static final int PERIOD_BIWEEKLY = 2;
    public static final int PERIOD_MONTHLY = 3;
    public static final int PERIOD_QUARTERLY = 4;
    public static final int PERIOD_YEARLY = 5;

    public static Date calculateNextDate(Date baseDate, int periodType) {
        Calendar calendar = Calendar.getInstance();
        calendar.setTime(baseDate);

        switch (periodType) {
            case PERIOD_DAILY:
                calendar.add(Calendar.DAY_OF_YEAR, 1);
                break;

            case PERIOD_WEEKLY:
                calendar.add(Calendar.WEEK_OF_YEAR, 1);
                break;

            case PERIOD_BIWEEKLY:
                calendar.add(Calendar.WEEK_OF_YEAR, 2);
                break;

            case PERIOD_MONTHLY:
                calendar.add(Calendar.MONTH, 1);
                break;

            case PERIOD_QUARTERLY:
                calendar.add(Calendar.MONTH, 3);
                break;

            case PERIOD_YEARLY:
                calendar.add(Calendar.YEAR, 1);
                break;
        }

        return calendar.getTime();
    }

    public static int getPeriodPosition(int periodType) {
        return switch (periodType) {
            case PERIOD_DAILY -> 0;
            case PERIOD_WEEKLY -> 1;
            case PERIOD_BIWEEKLY -> 2;
            case PERIOD_MONTHLY -> 3;
            case PERIOD_QUARTERLY -> 4;
            case PERIOD_YEARLY -> 5;
            default -> 3;
        };
    }

    public static int getPeriodTypeFromPosition(int position) {
        return switch (position) {
            case 0 -> PERIOD_DAILY;
            case 1 -> PERIOD_WEEKLY;
            case 2 -> PERIOD_BIWEEKLY;
            case 4 -> PERIOD_QUARTERLY;
            case 5 -> PERIOD_YEARLY;
            default -> PERIOD_MONTHLY;
        };
    }

    public static String getPeriodString(int periodType) {
        return switch (periodType) {
            case PERIOD_DAILY -> "Ежедневно";
            case PERIOD_WEEKLY -> "Еженедельно";
            case PERIOD_BIWEEKLY -> "Раз в две недели";
            case PERIOD_MONTHLY -> "Ежемесячно";
            case PERIOD_QUARTERLY -> "Ежеквартально";
            case PERIOD_YEARLY -> "Ежегодно";
            default -> "Неизвестно";
        };
    }
}
