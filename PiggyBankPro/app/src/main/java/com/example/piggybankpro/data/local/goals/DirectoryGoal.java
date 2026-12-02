package com.example.piggybankpro.data.local.goals;

import androidx.annotation.NonNull;

import com.example.piggybankpro.data.local.entities.GoalEntity;

public class DirectoryGoal extends Goal {
    private double calculatedAmount = 0.0;
    private double debtAmount = 0.0;
    private int debtGoalsCount;
    private int otherGoalsCount;
    private double maxDebtAmountAvailable = 0.0;


    public DirectoryGoal(@NonNull String title) {
        super(title);
        this.type = "DIRECTORY";
    }

    public DirectoryGoal(GoalEntity goalEntity) {
        super(goalEntity);
        calculatedAmount = goalEntity.getCalculatedAmount();
        debtAmount = goalEntity.getDebtAmount();
        debtGoalsCount = goalEntity.getDebtGoalsCount();
        otherGoalsCount = goalEntity.getOtherGoalsCount();
        maxDebtAmountAvailable = goalEntity.getMaxDebtAmountAvailable();
    }

    public double getCalculatedAmount() {
        return calculatedAmount;
    }

    public void setCalculatedAmount(double calculatedAmount) {
        this.calculatedAmount = calculatedAmount;
    }

    public double getDebtAmount() {
        return debtAmount;
    }

    public void setDebtAmount(double debtAmount) {
        this.debtAmount = debtAmount;
    }

    public int getDebtGoalsCount() {
        return debtGoalsCount;
    }

    public void setDebtGoalsCount(int debtGoalsCount) {
        this.debtGoalsCount = debtGoalsCount;
    }

    public int getOtherGoalsCount() {
        return otherGoalsCount;
    }

    public void setOtherGoalsCount(int otherGoalsCount) {
        this.otherGoalsCount = otherGoalsCount;
    }

    public double getMaxDebtAmountAvailable() {
        return maxDebtAmountAvailable;
    }

    public void setMaxDebtAmountAvailable(double maxDebtAmountAvailable) {
        this.maxDebtAmountAvailable = maxDebtAmountAvailable;
    }
}
