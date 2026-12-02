package com.example.piggybankpro.presentation.adapters.holders;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.piggybankpro.databinding.ItemGoalSelectionBinding;
import com.example.piggybankpro.presentation.adapters.SelectionItem;

public class GoalSelectionionViewHolder extends RecyclerView.ViewHolder {
    private final ItemGoalSelectionBinding binding;
    private final int left;
    private final int right;
    private final int bottom;
    private final int top;

    public GoalSelectionionViewHolder(@NonNull ItemGoalSelectionBinding binding) {
        super(binding.getRoot());
        this.binding = binding;

        left = binding.card.getPaddingLeft() * 2;
        right = binding.card.getPaddingRight();
        bottom = binding.card.getPaddingBottom();
        top = binding.card.getPaddingTop();
    }

    public void bind(SelectionItem item) {
        binding.textGoalName.setText(item.getGoal().getTitle());
        binding.card.setPadding(left * item.getLevel(), top, right, bottom);
        if (item.isOpen()) {
            binding.imageViewArrow.animate().rotation(-90).start();
        }
    }

    public ItemGoalSelectionBinding getBinding() {
        return binding;
    }
}
