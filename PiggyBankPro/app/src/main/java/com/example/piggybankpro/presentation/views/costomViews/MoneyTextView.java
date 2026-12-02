package com.example.piggybankpro.presentation.views.costomViews;

import android.content.Context;
import android.util.AttributeSet;

import androidx.appcompat.widget.AppCompatTextView;

public class MoneyTextView extends AppCompatTextView {
    private double amount = 0;

    public MoneyTextView(Context context) {
        super(context);
        init();
    }

    public MoneyTextView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    public MoneyTextView(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init();
    }

    private void init() {
        updateDisplay();
    }

    public void setAmount(Double amount) {
        if (amount == null) {
            setVisibility(GONE);
            return;
        }

        this.amount = amount;
        setVisibility(VISIBLE);
        updateDisplay();
    }

    public Double getAmount() {
        return amount;
    }

    private void updateDisplay() {
        setText(MoneyFormater.format(amount));
    }
}
