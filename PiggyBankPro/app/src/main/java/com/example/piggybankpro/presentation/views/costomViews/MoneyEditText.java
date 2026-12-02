package com.example.piggybankpro.presentation.views.costomViews;

import android.content.Context;
import android.content.res.TypedArray;
import android.text.Editable;
import android.text.InputType;
import android.text.method.DigitsKeyListener;
import android.util.AttributeSet;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.widget.AppCompatEditText;

import com.example.piggybankpro.R;
import com.example.piggybankpro.presentation.utils.SimpleTextWatcher;

import java.text.NumberFormat;
import java.text.ParsePosition;
import java.util.Locale;

public class MoneyEditText extends AppCompatEditText {
    private String currentText = "";
    private Double amount;

    public MoneyEditText(@NonNull Context context) {
        super(context);
        init(null);
    }

    public MoneyEditText(@NonNull Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init(attrs);
    }

    public MoneyEditText(@NonNull Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        init(attrs);
    }

    private void init(AttributeSet attrs) {
        setupInput();
        addTextChangedListener(new MoneyTextWatcher());
    }

    public void setAmount(Double amount) {
        setText(amount != null ? String.valueOf(amount) : "");
    }

    private void setupInput() {
        setKeyListener(DigitsKeyListener.getInstance(MoneyFormater.ALLOWED_CHARS));
        setInputType(InputType.TYPE_CLASS_TEXT);
        setRawInputType(InputType.TYPE_CLASS_NUMBER);
    }

    public Double getAmount() {
        return amount;
    }

    public void setError(String text) {
        super.setError(text);
        requestFocus();
    }

    public class MoneyTextWatcher extends SimpleTextWatcher {
        private static final NumberFormat format = NumberFormat.getInstance(Locale.US);

        @Override
        public void afterTextChanged(Editable editable) {
            var text = editable.toString();
            if (text.equals(currentText)) {
                return;
            }

            text = MoneyFormater.cleanFormat(text);

            if (text.isEmpty()) {
                amount = null;
                return;
            }

            var cursorPos = getSelectionEnd();

            ParsePosition pos = new ParsePosition(0);
            Number num = format.parse(text, pos);

            if (num == null || pos.getErrorIndex() != -1) {
                setText(currentText);
                setSelection(Math.max(cursorPos - 1, 0));
                return;
            }

            amount = num.doubleValue();

            currentText = MoneyFormater.formatAmount(text);
            var newPos = MoneyFormater.calculateNewCursorPosition(editable.toString(), cursorPos, currentText);
            setText(currentText = MoneyFormater.addCurrency(currentText));
            setSelection(newPos);
        }
    }
}
