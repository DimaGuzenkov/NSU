package com.example.piggybankpro.data.local.dao;

import android.util.Log;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Transaction;
import androidx.room.Update;

import com.example.piggybankpro.data.local.entities.GoalEntity;
import com.example.piggybankpro.data.local.entities.Id;

import java.util.List;

@Dao
public interface GoalDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insert(GoalEntity goal);

    @Update
    void update(GoalEntity goal);

    @Delete
    void delete(GoalEntity goal);

    @Transaction
    default void insertWithParentUpdate(GoalEntity goal) {
        insert(goal);

        updateCalculatedAmountForGoal(goal.getId());

        updateCalculatedAmountForAncestors(goal.getParentId());

        updatePositions(goal.getParentId(), goal);
    }

    default void updateCalculatedAmountForAncestors(Id id) {
        while (!id.id().isEmpty()) {
            updateCalculatedAmountForAncestor(id);
            id = getGoalByIdSync(id).getParentId();
        }
        updateCalculatedForRoot();
    }

    default void updatePositions(Id parentId, GoalEntity editedGoal) {
        if (parentId == null) {
            return;
        }
        var goals = getSubGoalsSync(parentId);
        if (goals.contains(editedGoal) &&
            goals.indexOf(editedGoal) != editedGoal.getOrderPosition()) {
            goals.remove(editedGoal);
            goals.add(editedGoal.getOrderPosition(), editedGoal);
        }
        for (int i = 0; i < goals.size(); ++i) {
            var goal = goals.get(i);
            if (goal.getOrderPosition() != i) {
                goal.setOrderPosition(i);
                update(goal);
            }
        }

    }

    @Transaction
    default void updateWithParentUpdate(GoalEntity goal) {
        GoalEntity oldGoal = getGoalByIdSync(goal.getId());
        var oldParentId = oldGoal.getParentId();
        var newParentId = goal.getParentId();
        boolean needToUpdate = !oldGoal.getCurrentAmount().equals(goal.getCurrentAmount()) || (goal.getDebt() ^ oldGoal.getDebt());

        update(goal);

        if (!oldParentId.equals(newParentId)) {
            updateCalculatedAmountForAncestors(oldParentId);
        }

        updateCalculatedAmountForGoal(goal.getId());
        if (needToUpdate || !newParentId.equals(oldParentId)) {
            updateCalculatedAmountForAncestors(newParentId);
        }

        updatePositions(oldParentId, goal);
        updatePositions(newParentId, goal);
    }

    @Transaction
    default void deleteWithParentUpdate(GoalEntity goal) {
        var parentId = goal.getParentId();

        delete(goal);

        updateCalculatedAmountForAncestors(parentId);
        updatePositions(parentId, goal);
    }

    @Query("UPDATE goals " +
            "SET calculated_amount = " +
            "    COALESCE(current_amount, 0) + " +
            "    COALESCE((SELECT SUM(calculated_amount) FROM goals AS children WHERE children.parent_id = goals.id AND children.is_debt = 0), 0) " +
            "WHERE id = :goalId")
    void updateCalculatedAmountForGoal(Id goalId);

    @Query("UPDATE goals " +
            "SET calculated_amount = " +
            "    COALESCE(current_amount, 0) + " +
            "    COALESCE((SELECT SUM(calculated_amount) FROM goals AS children WHERE children.parent_id='' AND id!='' AND children.is_debt = 0), 0) - " +
            "    COALESCE((SELECT SUM(target_amount - current_amount) FROM goals AS children WHERE id!='' AND children.is_debt = 1), 0) " +
            "WHERE id=''")
    void updateCalculatedForRoot();

    @Query("UPDATE goals " +
            "SET calculated_amount = " +
            "    COALESCE(current_amount, 0) + " +
            "    COALESCE((SELECT SUM(calculated_amount) FROM goals AS children WHERE children.parent_id = goals.id AND children.is_debt = 0), 0) " +
            "WHERE id = :goalId")
    void updateCalculatedAmountForAncestor(Id goalId);

    @Query("SELECT * FROM goals WHERE id!='' ORDER BY order_position")
    LiveData<List<GoalEntity>> getAllGoals();

    @Query("SELECT * FROM goals WHERE id = :goalId")
    LiveData<GoalEntity> getGoalById(@NonNull Id goalId);

    @Query("SELECT * FROM goals WHERE id = :goalId")
    GoalEntity getGoalByIdSync(@NonNull Id goalId);

    @Query("SELECT * FROM goals WHERE parent_id = :parentId ORDER BY order_position, created_at DESC")
    LiveData<List<GoalEntity>> getSubGoals(@NonNull Id parentId);

    @Query("SELECT * FROM goals WHERE parent_id = :parentId ORDER BY order_position, created_at DESC")
    List<GoalEntity> getSubGoalsSync(@NonNull Id parentId);

    @Query("SELECT SUM(calculated_amount) FROM goals WHERE parent_id = :parentId")
    LiveData<Double> getTotalSavedAmount(@NonNull Id parentId);

    @Query("WITH RECURSIVE subs AS ( " +
            "SELECT * FROM goals WHERE parent_id = :parentId " +
            "UNION ALL " +
            "SELECT g.* FROM goals g " +
            "INNER JOIN subs s ON g.parent_id = s.id) " +
            "SELECT * FROM subs")
    LiveData<List<GoalEntity>> getSubGoalsRecursive(@NonNull Id parentId);

    @Query("SELECT * FROM goals WHERE id=''")
    LiveData<GoalEntity> getRootGoal();
}
