package com.example.piggybankpro.presentation.views.costomViews;

import android.content.Context;
import android.util.AttributeSet;
import android.widget.TextView;

import androidx.annotation.Nullable;
import androidx.appcompat.widget.AppCompatTextView;

public class DaysLeftTextView extends AppCompatTextView {
    public DaysLeftTextView(Context context) {
        super(context);
    }

    public DaysLeftTextView(Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
    }

    public DaysLeftTextView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
    }

    public void setDaysLeft(Long daysLeft) {
        if (daysLeft != null) {
            setText(formatDays(daysLeft));
            setVisibility(VISIBLE);
        } else {
            setVisibility(GONE);
        }
    }

    private String formatDays(long days) {
        if (days == 0) {
            return "Сегодня";
        } else if (days == 1) {
            return "1 день";
        } else if (days < 5) {
            return days + " дня";
        } else if (days < 21) {
            return days + " дней";
        } else {
            long weeks = days / 7;
            if (weeks < 5) return weeks + " недели";
            return weeks + " недель";
        }
    }
}
