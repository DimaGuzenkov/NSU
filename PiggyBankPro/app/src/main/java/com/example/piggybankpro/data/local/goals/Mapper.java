package com.example.piggybankpro.data.local.goals;

import com.example.piggybankpro.data.local.entities.GoalEntity;

import java.util.ArrayList;
import java.util.List;

public class Mapper {
    public static Goal fromEntity(GoalEntity goal) {
        return switch (goal.getType()) {
            case "REGULAR" -> new Goal(goal);
            case "DIRECTORY" -> new DirectoryGoal(goal);
            case "AMOUNT" -> new FixedAmountGoal(goal);
            case "TIME" -> new TimeLimitedGoal(goal);
            default ->
                throw new IllegalStateException("Unexpected value: " + goal.getType());
        };
    }

    public static DirectoryGoal toDirectory(GoalEntity goal) {
        if ("DIRECTORY".equals(goal.getType())) {
            return new DirectoryGoal(goal);
        }
        throw new IllegalStateException("Unexpected type");
    }

    public static List<Goal> fromList(List<GoalEntity> entities) {
        List<Goal> goals = new ArrayList<>();
        for (GoalEntity entity : entities) {
            goals.add(Mapper.fromEntity(entity));
        }
        return goals;
    }

    public static GoalEntity toEntity(Goal goal) {
        return switch (goal.getType()) {
            case "REGULAR" -> new GoalEntity(goal);
            case "DIRECTORY" -> new GoalEntity( (DirectoryGoal) goal);
            case "AMOUNT" -> new GoalEntity( (FixedAmountGoal) goal);
            case "TIME" -> new GoalEntity( (TimeLimitedGoal) goal);
            default ->
                    throw new IllegalStateException("Unexpected value: " + goal.getType());
        };
    }
}
