package com.example.piggybankpro.presentation.adapters.holders.goalHolders;

import android.view.View;

import androidx.annotation.NonNull;
import androidx.cardview.widget.CardView;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.piggybankpro.R;
import com.example.piggybankpro.data.local.goals.DirectoryGoal;
import com.example.piggybankpro.data.local.goals.Goal;
import com.example.piggybankpro.databinding.ItemDirectoryGoalBinding;

public class DirectoryGoalViewHolder extends BaseGoalViewHolder<ItemDirectoryGoalBinding, DirectoryGoal> {
    public DirectoryGoalViewHolder(@NonNull ItemDirectoryGoalBinding binding) {
        super(binding);
    }

    @Override
    protected void bindGoalData(DirectoryGoal goal) {
        binding.textViewTitle.setText(goal.getTitle());

        binding.textViewTotalAmount.setAmount(goal.getCalculatedAmount());
        binding.textViewOwnAmount.setAmount(goal.getCurrentAmount());
        if (goal.getCalculatedAmount() == goal.getCurrentAmount()) {
            binding.textViewOwnAmount.setVisibility(View.GONE);
        } else {
            binding.textViewOwnAmount.setVisibility(View.VISIBLE);
        }
    }

    @Override
    protected void setupExtraListeners(DirectoryGoal goal) {
        binding.cardViewGoal.setOnClickListener(v -> {
            if (adapterListener != null) adapterListener.onGoalClick(goal);
        });
        binding.viewDetails.setOnClickListener(v -> {
            if (adapterListener != null) adapterListener.onGoalDetailsClick(goal);
        });
    }

    @Override
    public CardView getCardView() {
        return binding.cardViewGoal;
    }

//    public void bind(DirectoryGoal goal) {
//        binding.textViewTitle.setText(goal.getTitle());
//
//        binding.textViewTotalAmount.setAmount(goal.getCalculatedAmount());
//        binding.textViewOwnAmount.setAmount(goal.getCurrentAmount());
//        if (goal.getCalculatedAmount() == goal.getCurrentAmount()) {
//            binding.textViewOwnAmount.setVisibility(View.GONE);
//        } else {
//            binding.textViewOwnAmount.setVisibility(View.VISIBLE);
//        }
//    }

//    public void setHighlighted(boolean highlighted) {
//        var id = highlighted ? R.color.highlight_color : R.color.surface;
//        var el = highlighted ? 8f : 2f;
//        var color = ContextCompat.getColor(itemView.getContext(), id);
//        binding.cardViewGoal.setCardBackgroundColor(color);
//        binding.cardViewGoal.setCardElevation(el);
//    }

//    public ItemDirectoryGoalBinding getBinding() {
//        return binding;
//    }
}
