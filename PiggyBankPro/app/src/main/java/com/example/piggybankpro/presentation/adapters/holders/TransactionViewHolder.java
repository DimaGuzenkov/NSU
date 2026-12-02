package com.example.piggybankpro.presentation.adapters.holders;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.piggybankpro.data.local.entities.TransactionEntity;
import com.example.piggybankpro.databinding.ItemTransactionBinding;

public class TransactionViewHolder extends RecyclerView.ViewHolder {
    private static final int DepositColor = 0xFF4CAF50;
    private static final int WithdrawColor = 0xFFF44336;
    private final ItemTransactionBinding binding;

    public TransactionViewHolder(@NonNull ItemTransactionBinding binding) {
        super(binding.getRoot());
        this.binding = binding;
    }

    public void bind(TransactionEntity transaction) {
        binding.textViewAmount.setAmount(transaction.getAmount());

        binding.textViewDescription.setText(transaction.getDescription());

        binding.textViewDate.setDate(transaction.getTransactionDate());

        binding.textViewType.setText(transaction.getTransactionTypeString());
        binding.viewTypeIndicator.setBackgroundColor(transaction.getAmount() < 0 ? WithdrawColor : DepositColor);
    }
}
