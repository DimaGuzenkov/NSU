package com.example.piggybankpro.presentation.adapters;

import android.content.ClipDescription;
import android.view.DragEvent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.piggybankpro.data.local.entities.GoalEntity;
import com.example.piggybankpro.data.local.goals.DirectoryGoal;
import com.example.piggybankpro.data.local.goals.FixedAmountGoal;
import com.example.piggybankpro.data.local.goals.Goal;
import com.example.piggybankpro.data.local.goals.TimeLimitedGoal;
import com.example.piggybankpro.databinding.ItemAmountGoalBinding;
import com.example.piggybankpro.databinding.ItemDirectoryGoalBinding;
import com.example.piggybankpro.databinding.ItemDividerBinding;
import com.example.piggybankpro.databinding.ItemGoalBinding;
import com.example.piggybankpro.databinding.ItemTimeGoalBinding;
import com.example.piggybankpro.presentation.adapters.holders.goalHolders.AmountGoalViewHolder;
import com.example.piggybankpro.presentation.adapters.holders.goalHolders.BaseGoalViewHolder;
import com.example.piggybankpro.presentation.adapters.holders.goalHolders.DirectoryGoalViewHolder;
import com.example.piggybankpro.presentation.adapters.holders.DividerViewHolder;
import com.example.piggybankpro.presentation.adapters.holders.goalHolders.GoalViewHolder;
import com.example.piggybankpro.presentation.adapters.holders.goalHolders.TimeGoalViewHolder;

import java.util.ArrayList;
import java.util.List;

public class GoalAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {
    public interface OnGoalClickListener {
        void onGoalClick(Goal goal);
        void onGoalLongClick(Goal goal, View view);
        void onGoalDetailsClick(Goal goal);
        void onGoalDroppedOnGoal(Goal draggedGoal, Goal targetGoal);
        void onGoalDroppedBetween(Goal draggedGoal, int insertIndex);
    }

    public static final int TYPE_GOAL = 0;
    public static final int TYPE_DIVIDER = 1;
    public static final int TYPE_DIRECTORY = 2;
    public static final int TYPE_FIXED_AMOUNT = 3;
    public static final int TYPE_TIME_LIMITED = 4;

    private List<Goal> goals = new ArrayList<>();
    private final List<DividerPlaceholder> dividers = new ArrayList<>();
    public final OnGoalClickListener listener;
    private Goal draggedGoal;
    private int highlightedDividerPosition = -1;

    public GoalAdapter(List<Goal> goals, OnGoalClickListener listener) {
        this.listener = listener;
        updateGoals(goals);
    }

    private void createDividers(int count) {
        dividers.clear();
        if (count == 1) {
            return;
        }

        for (int i = 0; i < count; i++) {
            dividers.add(new DividerPlaceholder());
        }
    }

    public void updateGoals(List<Goal> goals) {
        this.goals = goals;
        createDividers(goals != null ? goals.size() + 1 : 0);

        notifyDataSetChanged();
    }

    public int getGoalCount() {
        return goals.size();
    }

    public void removeItem(int position) {
        goals.remove(position / 2);
        dividers.remove(dividers.size() - 1);
        notifyItemRemoved(position);
        notifyItemRemoved(getItemCount() + 1);
    }

    @Override
    public int getItemViewType(int position) {
        if (position % 2 == 0) {
            return TYPE_DIVIDER;
        }
        return switch (getGoalByPosition(position).getType()) {
            case "DIRECTORY" -> TYPE_DIRECTORY;
            case "TIME" -> TYPE_TIME_LIMITED;
            case "AMOUNT" -> TYPE_FIXED_AMOUNT;
            default -> TYPE_GOAL;
        };
    }

    @Override
    public int getItemCount() {
        return goals.size() + dividers.size();
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        LayoutInflater inflater = LayoutInflater.from(parent.getContext());

        return switch (viewType) {
            case TYPE_GOAL -> {
                var binding = ItemGoalBinding.inflate(inflater, parent, false);
                yield new GoalViewHolder(binding);
            }
            case TYPE_DIRECTORY -> {
                var binding = ItemDirectoryGoalBinding.inflate(inflater, parent, false);
                yield new DirectoryGoalViewHolder(binding);
            }
            case TYPE_FIXED_AMOUNT -> {
                var binding = ItemAmountGoalBinding.inflate(inflater, parent, false);
                yield new AmountGoalViewHolder(binding);
            }
            case TYPE_TIME_LIMITED -> {
                var binding = ItemTimeGoalBinding.inflate(inflater, parent, false);
                yield new TimeGoalViewHolder(binding);
            }
            default -> {
                var binding = ItemDividerBinding.inflate(inflater, parent, false);
                yield new DividerViewHolder(binding);
            }
        };
    }

    public List<Goal> getGoals() {
        return goals;
    }

    public Goal getGoalByPosition(int position) {
        return goals.get((position - 1) / 2);
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        if (holder instanceof DividerViewHolder dividerHolder) {
            setupDividerView(dividerHolder, position);
            return;
        }
        Goal baseGoal = getGoalByPosition(position);
        switch (getItemViewType(position)) {
            case TYPE_GOAL: {
                GoalViewHolder vh = (GoalViewHolder) holder;
                vh.bind(baseGoal);
                vh.setAdapterListener(listener);
                setupDragAndDrop(vh, position);
                break;
            }
            case TYPE_DIRECTORY: {
                DirectoryGoalViewHolder vh = (DirectoryGoalViewHolder) holder;
                vh.bind((DirectoryGoal) baseGoal);
                vh.setAdapterListener(listener);
                setupDragAndDrop(vh, position);
                break;
            }
            case TYPE_FIXED_AMOUNT: {
                AmountGoalViewHolder vh = (AmountGoalViewHolder) holder;
                vh.bind((FixedAmountGoal) baseGoal);
                vh.setAdapterListener(listener);
                setupDragAndDrop(vh, position);
                break;
            }
            case TYPE_TIME_LIMITED: {
                TimeGoalViewHolder vh = (TimeGoalViewHolder) holder;
                vh.bind((TimeLimitedGoal) baseGoal);
                vh.setAdapterListener(listener);
                setupDragAndDrop(vh, position);
                break;
            }
            default:
                break;
        }

    }

    private void setupDragAndDrop(BaseGoalViewHolder<?, ?> holder, int position) {
        var cardView = holder.getCardView();
        Goal goal = getGoalByPosition(position);
        cardView.setOnDragListener((v, event) -> {
            switch (event.getAction()) {
                case DragEvent.ACTION_DRAG_STARTED:
                    ClipDescription clipDescription = event.getClipDescription();
                    return clipDescription != null &&
                            clipDescription.hasMimeType(ClipDescription.MIMETYPE_TEXT_PLAIN);

                case DragEvent.ACTION_DRAG_ENTERED:
                    if (draggedGoal != null && !draggedGoal.getId().equals(goal.getId())) {
                        holder.setHighlighted(true);
                    }
                    return true;

                case DragEvent.ACTION_DRAG_EXITED, DragEvent.ACTION_DRAG_ENDED:
                    holder.setHighlighted(false);
                    return true;

                case DragEvent.ACTION_DROP:
                    if (draggedGoal != null && !draggedGoal.getId().equals(goal.getId())) {
                        listener.onGoalDroppedOnGoal(draggedGoal, goal);
                    }
                    holder.setHighlighted(false);
                    return true;

                default:
                    return false;
            }
        });
    }

    private void setupGoalView(GoalViewHolder holder, int position) {
        var goal = getGoalByPosition(position);
        var binding = holder.getBinding();
//        binding.cardViewGoal.setOnClickListener(v -> {
//            if (listener != null) {
//                listener.onGoalClick(goal);
//            }
//        });
//
//        binding.cardViewGoal.setOnLongClickListener(v -> {
//            if (listener != null) {
//                listener.onGoalLongClick(goal, v);
//                return true;
//            }
//            return false;
//        });
//
//        binding.viewDetails.setOnClickListener(v -> {
//            if (listener != null) {
//                listener.onGoalDetailsClick(goal);
//            }
//        });

        binding.cardViewGoal.setOnDragListener((v, event) -> {
            switch (event.getAction()) {
                case DragEvent.ACTION_DRAG_STARTED:
                    ClipDescription clipDescription = event.getClipDescription();
                    return clipDescription != null &&
                            clipDescription.hasMimeType(ClipDescription.MIMETYPE_TEXT_PLAIN);

                case DragEvent.ACTION_DRAG_ENTERED:
                    if (draggedGoal != null && !draggedGoal.getId().equals(goal.getId())) {
                        holder.setHighlighted(true);
                    }
                    return true;

                case DragEvent.ACTION_DRAG_EXITED, DragEvent.ACTION_DRAG_ENDED:
                    holder.setHighlighted(false);
                    return true;

                case DragEvent.ACTION_DROP:
                    if (draggedGoal != null && !draggedGoal.getId().equals(goal.getId())) {
                        listener.onGoalDroppedOnGoal(draggedGoal, goal);
                    }
                    holder.setHighlighted(false);
                    return true;

                default:
                    return false;
            }
//            return false;
        });
    }

    public void setDraggedGoal(Goal draggedGoal) {
        this.draggedGoal = draggedGoal;
    }

    private void setupDividerView(DividerViewHolder holder, int position) {
        holder.setHighlighted(position == highlightedDividerPosition);

        holder.itemView.setOnDragListener((v, event) -> {
            var insertIndex = position / 2;
            switch (event.getAction()) {
                case DragEvent.ACTION_DRAG_STARTED:
                    ClipDescription clipDescription = event.getClipDescription();
                    return clipDescription != null &&
                            clipDescription.hasMimeType(ClipDescription.MIMETYPE_TEXT_PLAIN);

                case DragEvent.ACTION_DRAG_ENTERED:
                    var goal = (Goal) event.getLocalState();
                    if (goal.getOrderPosition() != insertIndex && goal.getOrderPosition() != insertIndex - 1) {
                        highlightedDividerPosition = position;
                        notifyItemChanged(position);
                    }
                    return true;

                case DragEvent.ACTION_DRAG_EXITED:
                    if (highlightedDividerPosition == position) {
                        highlightedDividerPosition = -1;
                        notifyItemChanged(position);
                    }
                    return true;

                case DragEvent.ACTION_DROP:
                    if (draggedGoal != null && insertIndex != -1) {
                        if (draggedGoal.getOrderPosition() < insertIndex) {
                            listener.onGoalDroppedBetween(draggedGoal, insertIndex - 1);
                        } else {
                            listener.onGoalDroppedBetween(draggedGoal, insertIndex);
                        }
                    }

                    highlightedDividerPosition = -1;
                    notifyItemChanged(position);
                    return true;

                case DragEvent.ACTION_DRAG_ENDED:
                    highlightedDividerPosition = -1;
                    notifyItemChanged(position);
                    return true;
            }
            return false;
        });
    }

    private static class DividerPlaceholder {
    }
}