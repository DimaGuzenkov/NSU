package com.example.piggybankpro.presentation.adapters.holders.goalHolders;

import androidx.annotation.NonNull;
import androidx.cardview.widget.CardView;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.piggybankpro.R;
import com.example.piggybankpro.data.local.goals.TimeLimitedGoal;
import com.example.piggybankpro.databinding.ItemTimeGoalBinding;

public class TimeGoalViewHolder extends BaseGoalViewHolder<ItemTimeGoalBinding, TimeLimitedGoal> {
    public TimeGoalViewHolder(@NonNull ItemTimeGoalBinding binding) {
        super(binding);
    }

    @Override
    protected void bindGoalData(TimeLimitedGoal goal) {
        binding.textViewTitle.setText(goal.getTitle());
        binding.textViewOwnAmount.setAmount(goal.getCurrentAmount());
        binding.textViewTargetAmount.setAmount(goal.getTargetAmount());
        binding.progressBar.setProgress(goal.getProgressPercentage());
        binding.textViewDaysLeft.setDaysLeft(goal.getDaysRemaining());
    }

    @Override
    public CardView getCardView() {
        return binding.cardViewGoal;
    }
}
