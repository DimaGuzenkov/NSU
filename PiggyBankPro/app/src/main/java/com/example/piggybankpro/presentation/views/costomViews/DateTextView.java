package com.example.piggybankpro.presentation.views.costomViews;

import android.annotation.SuppressLint;
import android.content.Context;
import android.util.AttributeSet;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.widget.AppCompatTextView;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class DateTextView extends AppCompatTextView {
    @SuppressLint("ConstantLocale")
    private static final SimpleDateFormat sdf = new SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault());

    public DateTextView(Context context) {
        super(context);
    }

    public DateTextView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
    }

    public DateTextView(Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
    }

    public void setDate(Date date) {
        if (date != null) {
            setText(formatDate(date));
            setVisibility(VISIBLE);
        } else {
            setVisibility(GONE);
        }
    }

    public static String formatDate(@NonNull Date date) {
        return "Дата: " + sdf.format(date.getTime());
    }
}
