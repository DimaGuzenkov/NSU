package com.example.piggybankpro.presentation.adapters.holders.goalHolders;

import android.view.View;

import androidx.annotation.NonNull;
import androidx.cardview.widget.CardView;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;
import androidx.viewbinding.ViewBinding;

import com.example.piggybankpro.R;
import com.example.piggybankpro.data.local.goals.Goal;
import com.example.piggybankpro.databinding.ItemAmountGoalBinding;
import com.example.piggybankpro.presentation.adapters.GoalAdapter;

public abstract class BaseGoalViewHolder<B extends ViewBinding, G extends Goal> extends RecyclerView.ViewHolder {
    protected final B binding;
    protected Goal goal;

    public BaseGoalViewHolder(B binding) {
        super(binding.getRoot());
        this.binding = binding;
    }

    public void bind(G goal) {
        this.goal = goal;
        bindGoalData(goal);
        setupCommonListeners(goal);
        setupExtraListeners(goal); // для специфичных отличий
    }

    protected abstract void bindGoalData(G goal);

    // Общие слушатели (клик, длинный клик, детали)
    private void setupCommonListeners(G goal) {
        // Предполагаем, что все биндинги имеют поля cardViewGoal и viewDetails
        // Если у разных типов они называются по-разному – используем интерфейс
        var cardView = getCardView();
//        View detailsView = getDetailsView();
        if (cardView == null) {
            return;
        }

        cardView.setOnClickListener(v -> {
            if (adapterListener != null) adapterListener.onGoalDetailsClick(goal);
        });
        cardView.setOnLongClickListener(v -> {
            if (adapterListener != null) {
                adapterListener.onGoalLongClick(goal, v);
                return true;
            }
            return false;
        });

//        if (detailsView != null) {
//            detailsView.setOnClickListener(v -> {
//                if (adapterListener != null) adapterListener.onGoalDetailsClick(goal);
//            });
//        }
    }

    // Для специфичных отличий (переопределяется при необходимости)
    protected void setupExtraListeners(G goal) {
        // пустая заглушка
    }

    protected GoalAdapter.OnGoalClickListener adapterListener;

    public void setAdapterListener(GoalAdapter.OnGoalClickListener listener) {
        this.adapterListener = listener;
    }

//    private void setColor(boolean isDebt) {
//        var id = isDebt ? R.color.debt : R.color.background;
//        var color = ContextCompat.getColor(itemView.getContext(), id);
//        binding.viewTypeIndicator.setBackgroundColor(color);
//    }

    public abstract CardView getCardView();

    public void setHighlighted(boolean highlighted) {
        var id = highlighted ? R.color.highlight_color : R.color.surface;
        var el = highlighted ? 8f : 2f;
        var color = ContextCompat.getColor(itemView.getContext(), id);
        var cardView = getCardView();
        if (cardView != null) {
            cardView.setCardBackgroundColor(color);
            cardView.setCardElevation(el);
        }
    }

    public B getBinding() {
        return binding;
    }
}
