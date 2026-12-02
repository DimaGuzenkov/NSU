package com.example.piggybankpro.presentation.views.activities;

import android.content.ClipData;
import android.content.ClipDescription;
import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.view.DragEvent;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;

import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.ItemTouchHelper;

import com.example.piggybankpro.R;
import com.example.piggybankpro.data.local.converters.IdConverter;
import com.example.piggybankpro.data.local.entities.GoalEntity;
import com.example.piggybankpro.data.local.goals.Goal;
import com.example.piggybankpro.databinding.ActivityMainBinding;
import com.example.piggybankpro.presentation.adapters.GoalAdapter;
import com.example.piggybankpro.presentation.utils.SwipeItemTouchHelperCallback;
import com.example.piggybankpro.presentation.utils.ToastUtils;
import com.example.piggybankpro.presentation.viewmodels.GoalViewModel;
import com.example.piggybankpro.presentation.viewmodels.MainViewModel;
import com.example.piggybankpro.presentation.views.dialogs.ChangeAmountDialogs;

import java.util.ArrayList;
import java.util.Objects;

public class MainActivity extends AppCompatActivity implements
        SwipeItemTouchHelperCallback.OnSwipeListener,
        GoalAdapter.OnGoalClickListener {

    private ActivityMainBinding binding;
    private MainViewModel mainViewModel;
    private GoalViewModel goalViewModel;
    private GoalAdapter goalAdapter;
    private ChangeAmountDialogs dialog;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        setSupportActionBar(binding.toolbar);

        mainViewModel = new ViewModelProvider(this).get(MainViewModel.class);
        goalViewModel = new ViewModelProvider(this).get(GoalViewModel.class);
        dialog = new ChangeAmountDialogs(this, goalViewModel);

        setupRecyclerView();
        observeViewModel();
        setupFloatingActionButton();
        setupDragAndDrop();
        setupBackPress();

        var itemTouchHelper = new ItemTouchHelper(new SwipeItemTouchHelperCallback(this));
        itemTouchHelper.attachToRecyclerView(binding.emptyStateRecyclerView.getRecyclerView());
    }

    private void setupRecyclerView() {
        goalAdapter = new GoalAdapter(new ArrayList<>(), this);

        binding.nonDistributedAmountBlock.setOnClickListener(v -> {
            dialog.showTransferDialog(
                    mainViewModel.getCurrentParentId(),
                    mainViewModel.currentParentGoal.getValue().getCurrentAmount());
        });

        binding.emptyStateRecyclerView.setAdapter(goalAdapter);
    }

    private void setupBackPress() {
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (!mainViewModel.navigateBack()) {
                    setEnabled(false);
                    getOnBackPressedDispatcher().onBackPressed();
                }
            }
        });
    }

    @Override
    public void onGoalClick(Goal goal) {
        mainViewModel.navigateToGoal(goal);
    }

    @Override
    public void onGoalLongClick(Goal goal, View view) {
        goalAdapter.setDraggedGoal(goal);

        ClipData data = ClipData.newPlainText("goal_id", IdConverter.fromIdToStr(goal.getId()));

        View.DragShadowBuilder shadowBuilder = new View.DragShadowBuilder(view);
        view.setAlpha(0.5f);

        view.startDragAndDrop(data, shadowBuilder, goal, 0);

        view.setOnDragListener((v, event) -> {
            if (event.getAction() == DragEvent.ACTION_DRAG_ENDED) {
                v.setAlpha(1.0f);
            }
            return true;
        });
    }

    @Override
    public void onGoalDetailsClick(Goal goal) {
        Intent intent = new Intent(this, GoalDetailActivity.class);
        intent.putExtra("goal_id", IdConverter.fromIdToStr(goal.getId()));
        startActivity(intent);
    }

    @Override
    public void onGoalDroppedOnGoal(Goal draggedGoal, Goal targetGoal) {
        ToastUtils.display(this, draggedGoal.getTitle() + " to " + targetGoal.getTitle());
        goalViewModel.moveGoalTo(draggedGoal, targetGoal.getId());
    }

    @Override
    public void onGoalDroppedBetween(Goal draggedGoal, int insertIndex) {
        draggedGoal.setOrderPosition(insertIndex);
        goalViewModel.updateGoal(draggedGoal);
    }

    private void setupDragAndDrop() {
        binding.getRoot().setOnDragListener((v, event) -> switch (event.getAction()) {
            case DragEvent.ACTION_DRAG_STARTED ->
                    event.getClipDescription() != null &&
                    event.getClipDescription().hasMimeType(ClipDescription.MIMETYPE_TEXT_PLAIN);
            case DragEvent.ACTION_DROP -> {
                if (event.getLocalState() instanceof Goal draggedGoal) {
                    if (mainViewModel.hasGrandId()) {
                        goalViewModel.moveGoalTo(draggedGoal, mainViewModel.getGrandId());
                    }
                }
                yield true;
            }
            case DragEvent.ACTION_DRAG_ENDED -> true;
            default -> false;
        });
    }

    @Override
    public boolean onSupportNavigateUp() {
        return mainViewModel.navigateBack();
    }

    private void observeViewModel() {
        mainViewModel.currentParentGoal.observe(this, goal -> {
            Objects.requireNonNull(getSupportActionBar()).setTitle(goal.getTitle());
            Objects.requireNonNull(getSupportActionBar()).setDisplayHomeAsUpEnabled(goal.isReal());
            binding.nonDistributedAmountBlock.setVisibility(goal.isReal() ? View.VISIBLE : View.GONE);
            binding.textViewTotalSaved.setAmount(goal.getCalculatedAmount());
            binding.textViewNonDistributed.setAmount(goal.getCurrentAmount());
        });

        mainViewModel.getCurrentGoals().observe(this, goals ->
                goalAdapter.updateGoals(goals)
        );

        mainViewModel.currentParentId.observe(this, currentParentId ->
                dialog.setParentId(currentParentId)
        );
    }

    private void setupFloatingActionButton() {
        binding.fabAddGoal.setOnClickListener(view -> {
            Intent intent = new Intent(MainActivity.this, CreateGoalActivity.class);
            var currentParentId = mainViewModel.getCurrentParentId();
            intent.putExtra("parent_id", IdConverter.fromIdToStr(currentParentId));
            intent.putExtra("order_position", goalAdapter.getGoalCount());
            startActivity(intent);
        });
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_main, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        int id = item.getItemId();

        if (id == R.id.action_auto_deposit) {
            openAutoDeposit();
            return true;
        }

        return super.onOptionsItemSelected(item);
    }

    private void openAutoDeposit() {
        Intent intent = new Intent(this, AutoDepositActivity.class);
        startActivity(intent);
    }

    @Override
    public void deleteItem(int position) {
        new AlertDialog.Builder(this)
                .setTitle("Удаление цели")
                .setMessage(R.string.remove_question)
                .setPositiveButton("Удалить", (dialog, which) -> {
                    goalViewModel.deleteGoal(goalAdapter.getGoalByPosition(position));
                })
                .setNegativeButton("Отмена", null)
                .show();
    }
}