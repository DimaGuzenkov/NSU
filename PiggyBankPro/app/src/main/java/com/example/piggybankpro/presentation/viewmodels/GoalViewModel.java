package com.example.piggybankpro.presentation.viewmodels;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.example.piggybankpro.data.local.entities.GoalEntity;
import com.example.piggybankpro.data.local.entities.Id;
import com.example.piggybankpro.data.local.goals.Goal;
import com.example.piggybankpro.data.repository.GoalRepository;
import com.example.piggybankpro.data.repository.RepositoryFactory;

import java.util.List;

public class GoalViewModel extends AndroidViewModel {

    public final GoalRepository goalRepository;
    private final LiveData<List<Goal>> allGoals;
    private final MutableLiveData<String> errorMessage = new MutableLiveData<>();

    public GoalViewModel(@NonNull Application application) {
        super(application);
        goalRepository = RepositoryFactory.getInstance(application).getGoalRepository();
        allGoals = goalRepository.getAllGoals();
    }

    public LiveData<List<Goal>> getAllGoals() {
        return allGoals;
    }

    public LiveData<Goal> getGoalById(Id goalId) {
        return goalRepository.getGoalById(goalId);
    }

    public void createGoal(Goal goal) {
        try {
            goalRepository.insert(goal);
            errorMessage.setValue(null);
        } catch (Exception e) {
            errorMessage.setValue("Ошибка при создании цели: " + e.getMessage());
        }
    }

    public void updateGoal(Goal goal) {
        try {
            goalRepository.update(goal);
            errorMessage.setValue(null);
        } catch (Exception e) {
            errorMessage.setValue("Ошибка при обновлении цели: " + e.getMessage());
        }
    }

    public void deleteGoal(Goal goal) {
        try {
            goalRepository.delete(goal);
            errorMessage.setValue(null);
        } catch (Exception e) {
            errorMessage.setValue("Ошибка при удалении цели: " + e.getMessage());
        }
    }

    public void depositToGoal(Id goalId, double amount, String description) {
        try {
            if (amount <= 0) {
                errorMessage.setValue("Сумма пополнения должна быть больше нуля");
                return;
            }
            goalRepository.deposit(goalId, amount, description);
            errorMessage.setValue(null);
        } catch (Exception e) {
            errorMessage.setValue("Ошибка при пополнении: " + e.getMessage());
        }
    }

    public void withdrawFromGoal(Id goalId, double amount, String description) {
        try {
            if (amount <= 0) {
                errorMessage.setValue("Сумма списания должна быть больше нуля");
                return;
            }
            goalRepository.withdraw(goalId, amount, description);
            errorMessage.setValue(null);
        } catch (Exception e) {
            errorMessage.setValue("Ошибка при списании: " + e.getMessage());
        }
    }

    public void transferBetweenGoals(Id sourceGoalId, Id destGoalId, double amount, String description) {
        try {
            if (amount <= 0) {
                errorMessage.setValue("Сумма перевода должна быть больше нуля");
                return;
            }
            goalRepository.transfer(sourceGoalId, destGoalId, amount, description);
            errorMessage.setValue(null);
        } catch (Exception e) {
            errorMessage.setValue("Ошибка при переводе: " + e.getMessage());
        }
    }

    public void moveGoalTo(Goal goal, Id newParentId) {
        goal.setParentId(newParentId);
        goal.setOrderPosition(0);
        updateGoal(goal);
    }

    public LiveData<String> getErrorMessage() {
        return errorMessage;
    }

    public void clearError() {
        errorMessage.setValue(null);
    }

    public LiveData<List<Goal>> getAllSubGoals(Id parentId) {
        return goalRepository.getAllSubGoals(parentId);
    }
}