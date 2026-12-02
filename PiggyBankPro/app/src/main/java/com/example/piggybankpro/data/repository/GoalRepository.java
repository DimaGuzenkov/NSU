package com.example.piggybankpro.data.repository;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.Transformations;

import com.example.piggybankpro.data.local.database.AppDatabase;
import com.example.piggybankpro.data.local.database.DatabaseClient;
import com.example.piggybankpro.data.local.dao.GoalDao;
import com.example.piggybankpro.data.local.dao.TransactionDao;
import com.example.piggybankpro.data.local.entities.GoalEntity;
import com.example.piggybankpro.data.local.entities.Id;
import com.example.piggybankpro.data.local.entities.TransactionEntity;
import com.example.piggybankpro.data.local.goals.DirectoryGoal;
import com.example.piggybankpro.data.local.goals.Goal;
import com.example.piggybankpro.data.local.goals.Mapper;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;

public class GoalRepository {

    private final GoalDao goalDao;
    private final TransactionDao transactionDao;
    private final LiveData<List<Goal>> allGoals;
    private final Executor executor;

    public GoalRepository(Application application) {
        AppDatabase database = DatabaseClient.getInstance(application).getAppDatabase();
        goalDao = database.goalDao();
        transactionDao = database.transactionDao();
        LiveData<List<GoalEntity>> entityLiveData = goalDao.getAllGoals();
        allGoals = Transformations.map(entityLiveData, Mapper::fromList);
        executor = Executors.newSingleThreadExecutor();
    }

    public LiveData<List<Goal>> getAllGoals() {
        return allGoals;
    }

    public LiveData<Goal> getGoalById(Id goalId) {
        return Transformations.map(goalDao.getGoalById(goalId), Mapper::fromEntity);
    }

    public Goal getGoalByIdSync(Id goalId) {
        return Mapper.fromEntity(goalDao.getGoalByIdSync(goalId));
    }

    public void insert(Goal goal) {
        executor.execute(() -> {
            goalDao.insertWithParentUpdate(Mapper.toEntity(goal));
            if (goal.getCurrentAmount() > 0) {
                TransactionEntity transaction = new TransactionEntity(
                        goal.getId(),
                        goal.getCurrentAmount(),
                        "Начальная сумма",
                        TransactionEntity.TYPE_DEPOSIT
                );
                transactionDao.insert(transaction);
            }
        });
    }

    public void update(Goal goal) {
        executor.execute(() -> goalDao.updateWithParentUpdate(Mapper.toEntity(goal)));
    }

    public void up() {
        executor.execute(goalDao::updateCalculatedForRoot);
    }

    public void delete(Goal goal) {
        executor.execute(() -> goalDao.deleteWithParentUpdate(Mapper.toEntity(goal)));
    }

    public void deposit(Id goalId, Double amount, String description) {
        executor.execute(() -> {
            GoalEntity goal = goalDao.getGoalByIdSync(goalId);

            if (goal == null) {
                return;
            }

            goal.setCurrentAmount(goal.getCurrentAmount() + amount);
            goalDao.updateWithParentUpdate(goal);

            TransactionEntity transaction = new TransactionEntity(
                    goalId,
                    amount,
                    description,
                    TransactionEntity.TYPE_DEPOSIT
            );
            transactionDao.insert(transaction);
        });
    }

    public void withdraw(Id goalId, Double amount, String description) {
        executor.execute(() -> {
            try {
                GoalEntity goal = goalDao.getGoalByIdSync(goalId);

                if (goal == null || goal.getCurrentAmount() < amount) {
                    return;
                }

                goal.setCurrentAmount(goal.getCurrentAmount() - amount);
                goalDao.updateWithParentUpdate(goal);

                TransactionEntity transaction = new TransactionEntity(
                        goalId,
                        -amount,
                        description,
                        TransactionEntity.TYPE_WITHDRAWAL
                );
                transactionDao.insert(transaction);
            } catch (Exception ignored) {
            }
        });
    }

    public void transfer(Id sourceGoalId, Id destGoalId, double amount, String description) {
        executor.execute(() -> {
            try {
                GoalEntity sourceGoal = goalDao.getGoalByIdSync(sourceGoalId);
                GoalEntity destGoal = goalDao.getGoalByIdSync(destGoalId);

                if (sourceGoal == null || destGoal == null) {
                    return;
                }

                if (sourceGoal.getCurrentAmount() < amount) {
                    return;
                }

                sourceGoal.setCurrentAmount(sourceGoal.getCurrentAmount() - amount);
                goalDao.updateWithParentUpdate(sourceGoal);

                destGoal.setCurrentAmount(destGoal.getCurrentAmount() + amount);
                goalDao.updateWithParentUpdate(destGoal);

                TransactionEntity sourceTransaction = new TransactionEntity(
                        sourceGoalId,
                        destGoal.getTitle(),
                        -amount,
                        description
                );

                TransactionEntity destTransaction = new TransactionEntity(
                        destGoalId,
                        sourceGoal.getTitle(),
                        amount,
                        description
                );
                transactionDao.insert(sourceTransaction);
                transactionDao.insert(destTransaction);
            } catch (Exception ignored) {
            }
        });
    }

//    public void updatePositions(List<GoalEntity> goals) {
//        for (int i = 0; i < goals.size(); ++i) {
//            var goal = goals.get(i);
//            if (goal.getOrderPosition() != i) {
//                goal.setOrderPosition(i);
//                update(goal);
//            }
//        }
//    }

    public LiveData<List<Goal>> getSubGoals(@NonNull Id parentId) {
        return Transformations.map(goalDao.getSubGoals(parentId), Mapper::fromList);
    }

    public LiveData<Double> getTotalSavedAmount(Id parentId) {
        if (parentId == null) {
            throw new RuntimeException("Unknown parent_id: NULL");
        }
        return goalDao.getTotalSavedAmount(parentId);
    }

    public LiveData<List<Goal>> getAllSubGoals(@NonNull Id parentId) {
        return Transformations.map(goalDao.getSubGoalsRecursive(parentId), Mapper::fromList);
    }

    public LiveData<DirectoryGoal> getRootGoal() {
        return Transformations.map(goalDao.getRootGoal(), Mapper::toDirectory);
    }

    public LiveData<DirectoryGoal> getParentById(Id parentId) {
        return Transformations.map(goalDao.getGoalById(parentId), Mapper::toDirectory);
    }
}
