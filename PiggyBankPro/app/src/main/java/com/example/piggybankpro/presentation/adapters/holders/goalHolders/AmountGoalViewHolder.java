package com.example.piggybankpro.presentation.adapters.holders.goalHolders;

import androidx.annotation.NonNull;
import androidx.cardview.widget.CardView;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.piggybankpro.R;
import com.example.piggybankpro.data.local.goals.FixedAmountGoal;
import com.example.piggybankpro.databinding.ItemAmountGoalBinding;

public class AmountGoalViewHolder extends BaseGoalViewHolder<ItemAmountGoalBinding, FixedAmountGoal> {
    public AmountGoalViewHolder(@NonNull ItemAmountGoalBinding binding) {
        super(binding);
    }

    @Override
    protected void bindGoalData(FixedAmountGoal goal) {
        binding.textViewTitle.setText(goal.getTitle());
        binding.textViewOwnAmount.setAmount(goal.getCurrentAmount());
        binding.textViewTargetAmount.setAmount(goal.getTargetAmount());
        binding.progressBar.setProgress(goal.getProgressPercentage());
        setColor(goal.getDebt());
    }

    private void setColor(boolean isDebt) {
        var id = isDebt ? R.color.debt : R.color.background;
        var color = ContextCompat.getColor(itemView.getContext(), id);
        binding.viewTypeIndicator.setBackgroundColor(color);
    }

    @Override
    public CardView getCardView() {
        return binding.cardViewGoal;
    }
}
