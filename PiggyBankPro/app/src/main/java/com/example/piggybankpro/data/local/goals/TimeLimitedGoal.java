package com.example.piggybankpro.data.local.goals;

import androidx.annotation.NonNull;

import com.example.piggybankpro.data.local.entities.GoalEntity;

import java.util.Date;

public class TimeLimitedGoal extends Goal {
    @NonNull
    private Double targetAmount;
    @NonNull
    private Date targetDate;
    private Boolean isCompleted = false;
    private Date completedDate;

    public TimeLimitedGoal(@NonNull String title, @NonNull Double targetAmount, @NonNull Date targetDate) {
        super(title);
        this.targetAmount = targetAmount;
        this.targetDate = targetDate;
        this.type = "TIME";
    }

    public TimeLimitedGoal(GoalEntity goalEntity) {
        super(goalEntity);
        targetDate = goalEntity.getTargetDate();
        targetAmount = goalEntity.getTargetAmount();
        isCompleted = goalEntity.getIsCompleted();
        completedDate = goalEntity.getCompletedDate();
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

    @NonNull
    public Date getTargetDate() {
        return targetDate;
    }

    public void setTargetDate(Date targetDate) {
        this.targetDate = targetDate;
        this.updatedAt = new Date();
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

    public Long getDaysRemaining() {
        long diff = targetDate.getTime() - new Date().getTime();
        if (diff < 0) {
            return 0L;
        }

        return diff / (1000 * 60 * 60 * 24);
    }

    public double getAmountNeeded() {
        return Math.max(0, targetAmount - currentAmount);
    }
}
