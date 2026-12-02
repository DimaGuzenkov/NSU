package com.example.piggybankpro.presentation.adapters;

import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.piggybankpro.data.local.entities.GoalEntity;
import com.example.piggybankpro.data.local.goals.Goal;
import com.example.piggybankpro.databinding.ItemGoalSelectionBinding;
import com.example.piggybankpro.presentation.adapters.holders.GoalSelectionionViewHolder;

import java.util.ArrayList;
import java.util.List;

public class GoalSelectionAdapter extends RecyclerView.Adapter<GoalSelectionionViewHolder> {
    public interface OnGoalClickListener {
        void onGoalClick(Goal goal);
    }

    private List<SelectionItem> selectionItems;
    private final OnGoalClickListener listener;

    public GoalSelectionAdapter(List<Goal> goals, OnGoalClickListener listener) {
        this.listener = listener;
        updateGoals(goals);
    }

    public void updateGoals(List<Goal> goals) {
        List<SelectionItem> temp = new ArrayList<>();
        selectionItems = new ArrayList<>();

        for (var goal: goals) {
            temp.add(new SelectionItem(goal));
        }

        for (var item: temp) {
            var root = true;
            for (var item2: temp) {
                if (item2.getGoal().getId().equals(item.getGoal().getParentId())) {
                    item.incLevel();
                    item2.addItem(item);
                    root = false;
                }
            }
            if (root) {
                selectionItems.add(item);
            }
        }

        notifyDataSetChanged();
    }


    @NonNull
    @Override
    public GoalSelectionionViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        var inflater = LayoutInflater.from(parent.getContext());
        var binding = ItemGoalSelectionBinding.inflate(inflater, parent, false);
        return new GoalSelectionionViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull GoalSelectionionViewHolder holder, int position) {
        var item = getFromPosition(position);
        assert item != null;
        holder.bind(item);
        var binding = holder.getBinding();

        binding.imageViewArrow.setOnClickListener(v -> {
            var count = item.getCount();
            item.onClick();
            if (item.getCount() != count) {
                notifyDataSetChanged();
            }
        });

        binding.textGoalName.setOnClickListener(v -> {
            if (listener != null) {
                listener.onGoalClick(item.getGoal());
            }
        });
    }

    @Override
    public int getItemCount() {
        var count = 0;
        for (var item: selectionItems) {
            count += item.getCount();
        }
        return count;
    }

    private SelectionItem getFromPosition(int position) {
        var curPos = 0;
        for (var item: selectionItems) {
            if (curPos + item.getCount() > position) {
                return item.getRecursive(position - curPos);
            }
            curPos += item.getCount();
        }
        return null;
    }


}
