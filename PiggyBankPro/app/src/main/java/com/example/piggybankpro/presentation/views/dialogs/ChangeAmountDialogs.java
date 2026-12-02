package com.example.piggybankpro.presentation.views.dialogs;

import static com.example.piggybankpro.presentation.utils.ToastUtils.depositAmount;
import static com.example.piggybankpro.presentation.utils.ToastUtils.withdrawAmount;

import android.app.AlertDialog;
import android.view.View;

import androidx.appcompat.app.AppCompatActivity;

import com.example.piggybankpro.data.local.entities.GoalEntity;
import com.example.piggybankpro.data.local.entities.Id;
import com.example.piggybankpro.data.local.goals.FixedAmountGoal;
import com.example.piggybankpro.data.local.goals.Goal;
import com.example.piggybankpro.data.local.goals.TimeLimitedGoal;
import com.example.piggybankpro.databinding.DialogDepositWithdrawBinding;
import com.example.piggybankpro.presentation.viewmodels.GoalViewModel;

public class ChangeAmountDialogs {
    private final GoalViewModel goalViewModel;
    private final AppCompatActivity activity;

    private DialogDepositWithdrawBinding binding;

    private Goal destGoal = null;
    private Id parentId = new Id("");
    private double sourceAmount = 0.0;

    public ChangeAmountDialogs(AppCompatActivity activity, GoalViewModel goalViewModel) {
        this.activity = activity;
        this.goalViewModel = goalViewModel;
    }

    private AlertDialog.Builder initUi(String title) {
        AlertDialog.Builder builder = new AlertDialog.Builder(activity);

        builder.setTitle(title);

        binding = DialogDepositWithdrawBinding.inflate(activity.getLayoutInflater());
        builder.setView(binding.getRoot());

        binding.buttonGoalPicker.setOnClickListener(v -> {
            GoalSelectionDialogFragment dialog = new GoalSelectionDialogFragment(parentId, goal -> {
                destGoal = goal;
                binding.buttonGoalPicker.setText(destGoal.getTitle());
                if (destGoal instanceof FixedAmountGoal amountGoal) {
                    if (binding.editTextAmount.getAmount() == null) {
                        binding.editTextAmount.setAmount(Math.min(amountGoal.getAmountNeeded(), sourceAmount));
                    }
                }

                if (destGoal instanceof TimeLimitedGoal amountGoal) {
                    if (binding.editTextAmount.getAmount() == null) {
                        binding.editTextAmount.setAmount(Math.min(amountGoal.getAmountNeeded(), sourceAmount));
                    }
                }
            });

            dialog.show(activity.getSupportFragmentManager(), "GoalSelectionDialog");
        });

        builder.setNegativeButton("Отмена", null);

        return builder;
    }

    public void showDepositDialog(Id goalId) {
        var builder = initUi("Пополнение цели");
        binding.buttonGoalPicker.setVisibility(View.GONE);
        builder.setPositiveButton("Пополнить", (dialog, which) ->
                depositDialog(goalId)
        );
        builder.show();
    }

    private void depositDialog(Id goalId) {
        String description = binding.editTextDescription.getText().toString().trim();

        var amount = binding.editTextAmount.getAmount();
        if (amount == null) {
            binding.editTextAmount.setError("Необходимо указать сумму");
            return;
        }

        if (amount > 0) {
            goalViewModel.depositToGoal(goalId, amount, description);
            depositAmount(activity);
        }
    }

    public void showWithdrawDialog(Id goalId, double goalAmount) {
        var builder = initUi("Списание с цели");
        binding.buttonGoalPicker.setVisibility(View.GONE);
        builder.setPositiveButton("Списать", (dialog, which) ->
                withdrawDialog(goalId, goalAmount));
        builder.show();
    }

    private void withdrawDialog(Id goalId, double goalAmount) {
        String description = binding.editTextDescription.getText().toString().trim();

        var amount = binding.editTextAmount.getAmount();
        if (amount == null) {
            binding.editTextAmount.setError("Необходимо указать сумму");
            return;
        }

        if (amount <= 0) {
            return;
        }

        if (goalAmount >= amount) {
            goalViewModel.withdrawFromGoal(goalId, amount, description);
            withdrawAmount(activity);
        } else {
            binding.editTextAmount.setError("Недостаточно средств");
        }
    }

    public void setParentId(Id parentId) {
        this.parentId = parentId;
    }

    public void showTransferDialog(Id sourceGoalId, double amount) {
        var builder = initUi("Перевод средств");
        binding.buttonGoalPicker.setVisibility(View.VISIBLE);
        sourceAmount = amount;

        builder.setPositiveButton("Перевести", (dialog, which) ->
                transferDialog(sourceGoalId, amount)
        );
        builder.show();
    }

    private void transferDialog(Id sourceGoalId, double sourceAmount) {
        if (destGoal == null) {
            binding.buttonGoalPicker.setError("Выберите цель для перевода");
            binding.buttonGoalPicker.requestFocus();
            return;
        }

        if (sourceGoalId.equals(destGoal.getId())) {
            binding.buttonGoalPicker.setError("Выберите другую цель");
            return;
        }

        var amount = binding.editTextAmount.getAmount();
        if (amount == null) {
            binding.editTextAmount.setError("Необходимо указать сумму");
            return;
        }

        if (amount <= 0) {
            return;
        }

        if (sourceAmount >= amount) {
            String description = binding.editTextDescription.getText().toString().trim();
            goalViewModel.transferBetweenGoals(sourceGoalId, destGoal.getId(), amount, description);
        } else {
            binding.editTextAmount.setError("Недостаточно средств");
        }
    }
}
