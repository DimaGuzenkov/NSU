package com.example.piggybankpro.presentation.adapters.holders.goalHolders;

import androidx.annotation.NonNull;
import androidx.cardview.widget.CardView;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.piggybankpro.R;
import com.example.piggybankpro.data.local.goals.Goal;
import com.example.piggybankpro.databinding.ItemGoalBinding;

public class GoalViewHolder extends BaseGoalViewHolder<ItemGoalBinding, Goal> {
    public GoalViewHolder(@NonNull ItemGoalBinding binding) {
        super(binding);
    }

    @Override
    protected void bindGoalData(Goal goal) {
        binding.textViewTitle.setText(goal.getTitle());
        binding.textViewOwnAmount.setAmount(goal.getCurrentAmount());
    }

    @Override
    public CardView getCardView() {
        return binding.cardViewGoal;
    }
}
