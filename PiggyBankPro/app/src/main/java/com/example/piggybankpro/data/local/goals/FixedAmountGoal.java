package com.example.piggybankpro.data.local.goals;

import androidx.annotation.NonNull;

import com.example.piggybankpro.data.local.entities.GoalEntity;

import java.util.Date;

public class FixedAmountGoal extends Goal {
    @NonNull
    private Double targetAmount;
    private Boolean isCompleted = false;
    private Date completedDate;
    private Boolean isDebt;

    public FixedAmountGoal(@NonNull String title, @NonNull Double targetAmount, Boolean isDebt) {
        super(title);
        this.targetAmount = targetAmount;
        this.isDebt = isDebt;
        this.type = "AMOUNT";
    }

    public FixedAmountGoal(GoalEntity goalEntity) {
        super(goalEntity);
        targetAmount = goalEntity.getTargetAmount();
        isCompleted = goalEntity.getIsCompleted();
        completedDate = goalEntity.getCompletedDate();
        isDebt = goalEntity.getDebt();
    }

    @NonNull
    public Double getTargetAmount() {
        return targetAmount;
    }

    public void setTargetAmount(Double targetAmount) {
        this.targetAmount = targetAmount;
        this.updatedAt = new Date();
    }

    @Override
    public void setCurrentAmount(Double currentAmount) {
        super.setCurrentAmount(currentAmount);

        if (currentAmount >= targetAmount) {
            this.isCompleted = true;
            this.completedDate = new Date();
        } else if (this.isCompleted) {
            this.isCompleted = false;
            this.completedDate = null;
        }
    }

    public Boolean getIsCompleted() {
        return isCompleted;
    }

    public void setIsCompleted(Boolean completed) {
        isCompleted = completed;
        this.updatedAt = new Date();
        this.completedDate = completed ? new Date() : null;
    }

    public Date getCompletedDate() {
        return completedDate;
    }

    public void setCompletedDate(Date completedDate) {
        this.completedDate = completedDate;
        this.updatedAt = new Date();
    }

    public Double getProgressPercentage() {
        if (targetAmount == 0) {
            return null;
        }
        return (currentAmount / targetAmount) * 100;
    }

    public Double getAmountNeeded() {
        return Math.max(0, targetAmount - currentAmount);
    }

    public Boolean getDebt() {
        return isDebt;
    }

    public void setDebt(Boolean debt) {
        isDebt = debt;
    }
}
