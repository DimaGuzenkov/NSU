package com.example.piggybankpro.presentation.adapters;

import com.example.piggybankpro.data.local.entities.GoalEntity;
import com.example.piggybankpro.data.local.entities.Id;
import com.example.piggybankpro.data.local.goals.Goal;

import java.util.ArrayList;
import java.util.List;

public class SelectionItem {
    private final Goal goal;
    private final List<SelectionItem> subSelectionItems = new ArrayList<>();
    private boolean open = false;
    private int level = 1;

    public SelectionItem(Goal goal) {
        this.goal = goal;
    }

    public void addItem(SelectionItem selectionItem) {
        subSelectionItems.add(selectionItem);
    }

    public void incLevel() {
        level++;
        subSelectionItems.forEach(SelectionItem::incLevel);
    }

    public int getLevel() {
        return level;
    }

    public boolean isOpen() {
        return open;
    }

    public void onClick() {
        open = !open;
    }

    public SelectionItem getRecursive(int position) {
        if (position == 0) {
            return this;
        }
        if (!open) {
            throw new RuntimeException("Не туда!");
        }
        var curPos = 1;
        for (var item: subSelectionItems) {
            if (curPos + item.getCount() > position) {
                return item.getRecursive(position - curPos);
            }
            curPos += item.getCount();
        }
        return null;
    }

    public int getCount() {
        var count = 1;

        if (!open) {
            return count;
        }

        for (var item: subSelectionItems) {
            count += item.getCount();
        }
        return count;
    }

    public Goal getGoal() {
        return goal;
    }
}
