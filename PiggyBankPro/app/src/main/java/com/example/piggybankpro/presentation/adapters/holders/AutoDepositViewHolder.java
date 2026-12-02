package com.example.piggybankpro.presentation.adapters.holders;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.piggybankpro.R;
import com.example.piggybankpro.data.local.entities.AutoDepositEntity;
import com.example.piggybankpro.databinding.ItemAutoDepositBinding;
import com.example.piggybankpro.presentation.utils.DateUtils;

public class AutoDepositViewHolder extends RecyclerView.ViewHolder {
    private final ItemAutoDepositBinding binding;

    public AutoDepositViewHolder(@NonNull ItemAutoDepositBinding binding) {
        super(binding.getRoot());
        this.binding = binding;
    }

    public void bind(AutoDepositEntity autoDeposit) {
        binding.textViewName.setText(autoDeposit.getName());
        binding.textViewAmount.setAmount(autoDeposit.getAmount());
        binding.textViewPeriod.setText(DateUtils.getPeriodString(autoDeposit.getPeriodType()));

        binding.textViewNextExecution.setDate(autoDeposit.getNextExecutionDate());

        binding.switchActive.setChecked(autoDeposit.getIsActive());

        binding.imageViewIcon.setImageResource(R.drawable.ic_money);

        if (autoDeposit.getIsActive()) {
            binding.cardViewAutoDeposit.setCardBackgroundColor(
                    itemView.getContext().getResources().getColor(R.color.active, null)
            );
        } else {
            binding.cardViewAutoDeposit.setCardBackgroundColor(
                    itemView.getContext().getResources().getColor(R.color.inactive, null)
            );
        }
    }

    public ItemAutoDepositBinding getBinding() {
        return binding;
    }
}
