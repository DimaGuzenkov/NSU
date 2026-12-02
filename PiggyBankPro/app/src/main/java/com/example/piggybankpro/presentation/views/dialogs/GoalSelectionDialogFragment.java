package com.example.piggybankpro.presentation.views.dialogs;

import android.app.Dialog;
import android.os.Bundle;
import android.text.Editable;
import android.view.View;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.DialogFragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.piggybankpro.data.local.entities.GoalEntity;
import com.example.piggybankpro.data.local.entities.Id;
import com.example.piggybankpro.data.local.goals.Goal;
import com.example.piggybankpro.databinding.DialogGoalSelectionBinding;
import com.example.piggybankpro.presentation.adapters.GoalSelectionAdapter;
import com.example.piggybankpro.presentation.utils.SimpleTextWatcher;
import com.example.piggybankpro.presentation.viewmodels.GoalViewModel;

import java.util.ArrayList;
import java.util.List;

public class GoalSelectionDialogFragment extends DialogFragment {
    private GoalSelectionAdapter adapter;
    private GoalViewModel goalViewModel;
    private OnGoalSelectedListener listener;
    private final Id parentId;

    private DialogGoalSelectionBinding binding;

    public interface OnGoalSelectedListener {
        void onGoalSelected(Goal goal);
    }

    public static GoalSelectionDialogFragment newInstance() {
        return new GoalSelectionDialogFragment(new Id(""), null);
    }

    public GoalSelectionDialogFragment(Id parentId, OnGoalSelectedListener listener) {
        this.listener = listener;
        this.parentId = parentId;
    }

    public void setOnGoalSelectedListener(OnGoalSelectedListener listener) {
        this.listener = listener;
    }

    @NonNull
    @Override
    public Dialog onCreateDialog(@Nullable Bundle savedInstanceState) {
        var activity = requireActivity();
        AlertDialog.Builder builder = new AlertDialog.Builder(activity);

        binding = DialogGoalSelectionBinding.inflate(activity.getLayoutInflater());
        builder.setView(binding.getRoot());

        setupViews();
        setupViewModel();

        builder.setView(binding.getRoot())
                .setTitle("Выберите цель")
                .setNegativeButton("Отмена", (dialog, which) -> dialog.dismiss());

        return builder.create();
    }

    private void setupViews() {
        binding.recyclerView.setLayoutManager(new LinearLayoutManager(requireContext()));
        adapter = new GoalSelectionAdapter(new ArrayList<>(), goal -> {
            if (listener != null) {
                listener.onGoalSelected(goal);
            }
            dismiss();
        });
        binding.recyclerView.setAdapter(adapter);

        binding.searchEditText.setOnFocusChangeListener((v, hasFocus) -> {
            if (!hasFocus) {
                v.clearFocus();
            }
        });

        binding.searchEditText.addTextChangedListener(new SimpleTextWatcher() {
            @Override
            public void afterTextChanged(Editable editable) {
                filterGoals(editable.toString());
            }
        });
    }

    private void setupViewModel() {
        goalViewModel = new ViewModelProvider(requireActivity()).get(GoalViewModel.class);

        goalViewModel.getAllSubGoals(parentId).observe(this, goals -> {
            if (goals != null && !goals.isEmpty()) {
                adapter.updateGoals(goals);
                updateEmptyView(false);
            } else {
                updateEmptyView(true);
            }
        });
    }

    private void filterGoals(String query) {
        goalViewModel.getAllSubGoals(parentId).observe(this, goals -> {
            if (goals == null) {
                updateEmptyView(true);
                return;
            }

            if (query == null || query.trim().isEmpty()) {
                adapter.updateGoals(goals);
                updateEmptyView(goals.isEmpty());
                return;
            }

            List<Goal> filtered = new ArrayList<>();
            String searchQuery = query.toLowerCase();

            for (Goal goal : goals) {
                if (goal.getTitle().toLowerCase().contains(searchQuery)) {
                    filtered.add(goal);
                }
            }

            adapter.updateGoals(filtered);
            updateEmptyView(filtered.isEmpty());
        });
    }

    private void updateEmptyView(boolean isEmpty) {
        View view = getView();
        if (view != null) {
            if (isEmpty) {
                binding.recyclerView.setVisibility(View.GONE);
                binding.emptyView.setVisibility(View.VISIBLE);
                binding.emptyView.setText("Цели не найдены");
            } else {
                binding.recyclerView.setVisibility(View.VISIBLE);
                binding.emptyView.setVisibility(View.GONE);
            }
        }
    }
}
