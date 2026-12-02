package com.example.piggybankpro.presentation.viewmodels;

import android.app.Application;
import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MediatorLiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.Transformations;
import com.example.piggybankpro.data.local.entities.GoalEntity;
import com.example.piggybankpro.data.local.entities.Id;
import com.example.piggybankpro.data.local.goals.DirectoryGoal;
import com.example.piggybankpro.data.local.goals.Goal;
import com.example.piggybankpro.data.repository.GoalRepository;
import com.example.piggybankpro.data.repository.RepositoryFactory;

import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.Stack;

public class MainViewModel extends AndroidViewModel {

    private final GoalRepository goalRepository;
    public final MutableLiveData<Id> currentParentId = new MutableLiveData<>(new Id(""));
    private final Stack<Id> navigationStack = new Stack<>();

    private LiveData<List<Goal>> currentGoals;
    public LiveData<DirectoryGoal> currentParentGoal;

    public MainViewModel(@NonNull Application application) {
        super(application);
        goalRepository = RepositoryFactory.getInstance(application).getGoalRepository();

        initLiveData();
    }

    private void initLiveData() {
        currentGoals = Transformations.switchMap(currentParentId, goalRepository::getSubGoals);
        currentParentGoal = Transformations.switchMap(currentParentId, goalRepository::getParentById);
    }

    public LiveData<List<Goal>> getCurrentGoals() {
        return currentGoals;
    }

    public Id getCurrentParentId() {
        return currentParentId.getValue();
    }

    public void navigateToGoal(Goal goal) {
        navigationStack.push(currentParentId.getValue());
        currentParentId.setValue(goal.getId());
    }

    public boolean navigateBack() {
        if (!navigationStack.isEmpty()) {
            currentParentId.setValue(navigationStack.pop());
            return true;
        }
        return false;
    }

    public boolean hasGrandId() {
        return !navigationStack.isEmpty();
    }

    public Id getGrandId() {
        return navigationStack.peek();
    }

//    public void dropInto(GoalEntity droppedGoal, GoalEntity targetGoal) {
//        droppedGoal.setParentId(targetGoal.getId());
//        droppedGoal.setOrderPosition(0);
//        goalRepository.update(droppedGoal);
//    }

//    public void dropOut(GoalEntity goal) {
//        if (navigationStack.isEmpty()) {
//            return;
//        }
//        goal.setParentId(navigationStack.peek());
//        goal.setOrderPosition(0);
//        goalRepository.update(goal);
//    }

//    public void deleteGoal(GoalEntity goal) {
//        goalRepository.delete(goal);
//    }

    public void setCurrentParentId(Id parentId) {
        navigationStack.clear();
        currentParentId.setValue(parentId);
    }

//    public void updatePosition(GoalEntity draggedGoal, int newPosition) {
//        if (newPosition == draggedGoal.getOrderPosition()) {
//            return;
//        }
//
//        draggedGoal.setOrderPosition(newPosition);
//        goalRepository.update(draggedGoal);
//    }

//    public LiveData<List<GoalEntity>> getAllGoals() {
//        return goalRepository.getAllGoals();
//    }

    public static class AbsentLiveData<T> extends LiveData<T> {
        public static <T> LiveData<T> create() {
            return new AbsentLiveData<>();
        }

        private AbsentLiveData() {
            postValue(null);
        }
    }
}