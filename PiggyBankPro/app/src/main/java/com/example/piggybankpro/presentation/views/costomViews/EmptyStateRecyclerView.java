package com.example.piggybankpro.presentation.views.costomViews;

import android.content.Context;
import android.content.res.TypedArray;
import android.util.AttributeSet;
import android.view.LayoutInflater;
import android.widget.FrameLayout;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.example.piggybankpro.R;

public class EmptyStateRecyclerView extends FrameLayout {

    private RecyclerView recyclerView;
    private TextView emptyTextView;

    public EmptyStateRecyclerView(@NonNull Context context) {
        super(context);
        init(context, null);
    }

    public EmptyStateRecyclerView(@NonNull Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        init(context, attrs);
    }

    public EmptyStateRecyclerView(@NonNull Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init(context, attrs);
    }

    private void init(Context context, AttributeSet attrs) {
        LayoutInflater.from(context).inflate(R.layout.view_empty_state_recycler, this, true);

        recyclerView = findViewById(R.id.recycler_view_inside);
        emptyTextView = findViewById(R.id.text_view_empty_inside);

        getAttrs(attrs);

        recyclerView.setLayoutManager(new LinearLayoutManager(context));
    }

    private void getAttrs(AttributeSet attrs) {
        if (attrs == null) {
            return;
        }

        try (TypedArray ta = getContext().obtainStyledAttributes(attrs, R.styleable.EmptyStateRecyclerView)) {
            emptyTextView.setText(ta.getString(R.styleable.EmptyStateRecyclerView_emptyStateName));
        }
    }

    public void setAdapter(RecyclerView.Adapter adapter) {
        recyclerView.setAdapter(adapter);
        updateEmptyState();

        adapter.registerAdapterDataObserver(new RecyclerView.AdapterDataObserver() {
            @Override
            public void onChanged() {
                updateEmptyState();
            }

            @Override
            public void onItemRangeInserted(int positionStart, int itemCount) {
                updateEmptyState();
            }

            @Override
            public void onItemRangeRemoved(int positionStart, int itemCount) {
                updateEmptyState();
            }
        });
    }

    public void addItemDecoration(RecyclerView.ItemDecoration decor) {
        recyclerView.addItemDecoration(decor);
    }

    private void updateEmptyState() {
        var adapter = recyclerView.getAdapter();
        if (adapter != null && adapter.getItemCount() > 0) {
            recyclerView.setVisibility(VISIBLE);
            emptyTextView.setVisibility(GONE);
        } else {
            recyclerView.setVisibility(GONE);
            emptyTextView.setVisibility(VISIBLE);
        }
    }

    public RecyclerView getRecyclerView() {
        return recyclerView;
    }

    public void setEmptyText(String text) {
        emptyTextView.setText(text);
    }

    public void setLayoutManager(RecyclerView.LayoutManager layoutManager) {
        recyclerView.setLayoutManager(layoutManager);
    }
}