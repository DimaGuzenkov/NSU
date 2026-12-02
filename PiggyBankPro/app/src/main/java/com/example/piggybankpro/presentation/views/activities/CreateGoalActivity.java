package com.example.piggybankpro.presentation.views.activities;

import android.app.DatePickerDialog;
import android.graphics.Color;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;

import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;

import com.example.piggybankpro.R;
import com.example.piggybankpro.data.local.converters.IdConverter;
import com.example.piggybankpro.data.local.entities.GoalEntity;
import com.example.piggybankpro.data.local.entities.Id;
import com.example.piggybankpro.data.local.goals.FixedAmountGoal;
import com.example.piggybankpro.data.local.goals.Mapper;
import com.example.piggybankpro.data.local.goals.TimeLimitedGoal;
import com.example.piggybankpro.databinding.ActivityCreateGoalBinding;
import com.example.piggybankpro.presentation.viewmodels.GoalViewModel;

import static com.example.piggybankpro.presentation.utils.ToastUtils.*;
import static com.example.piggybankpro.presentation.views.costomViews.DateTextView.formatDate;

import com.github.dhaval2404.colorpicker.ColorPickerDialog;
import com.github.dhaval2404.colorpicker.model.ColorShape;

import java.util.Calendar;
import java.util.Date;
import java.util.Objects;

public class CreateGoalActivity extends AppCompatActivity {
    private ActivityCreateGoalBinding binding;

    private GoalViewModel goalViewModel;
    private Date targetDate;
    private int selectedColor;
    private Id editingGoalId;
    private String goalType = "REGULAR";

    private Id parentId;
    private Integer orderPosition;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        binding = ActivityCreateGoalBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        setSupportActionBar(binding.toolbar);
        Objects.requireNonNull(getSupportActionBar()).setDisplayHomeAsUpEnabled(true);

        goalViewModel = new ViewModelProvider(this).get(GoalViewModel.class);

        editingGoalId = IdConverter.fromStrToId(getIntent().getStringExtra("goal_id"));
        parentId = IdConverter.fromStrToId(getIntent().getStringExtra("parent_id"));
        orderPosition = getIntent().getIntExtra("order_position", 0);

        setupGoalTypeAdapter();
        setupListeners();

        if (editingGoalId != null) {
            loadGoalData();
        } else {
            setTargetDate(null);
            setSelectedColor(Color.parseColor("#4CAF50"));
        }

        observeViewModel();
    }

    private void setupGoalTypeAdapter() {
        ArrayAdapter<CharSequence> periodAdapter = ArrayAdapter.createFromResource(
                this,
                R.array.goal_types,
                android.R.layout.simple_spinner_item
        );
        periodAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        binding.spinnerGoalType.setAdapter(periodAdapter);
    }

    private void setupListeners() {
        binding.buttonDatePicker.setOnClickListener(v -> showDatePickerDialog());
        binding.buttonColorPicker.setOnClickListener(v -> showColorPickerDialog());
        binding.buttonSave.setOnClickListener(v -> saveGoal());

        binding.buttonDatePicker.setOnClickListener(v -> showDatePickerDialog());

        binding.buttonClearDate.setOnClickListener(v -> setTargetDate(null));

        binding.spinnerGoalType.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                // Получаем выбранный элемент
                String selectedItem = parent.getItemAtPosition(position).toString();
                switch (selectedItem) {
                    case "Простая цель":
                        setupRegularGoalView();
                        goalType = "REGULAR";
                        break;
                    case "Цель с конечной суммой":
                        setupAmountGoalView();
                        goalType = "AMOUNT";
                        break;
                    case "Цель с конечными суммой и временем":
                        setupTimeGoalView();
                        goalType = "TIME";
                        break;
                    case "Папка":
                        setupRegularGoalView();
                        goalType = "DIRECTORY";
                        break;
                    default:
                        setupRegularGoalView();
                        goalType = "REGULAR";
                }
            }

            @Override
            public void onNothingSelected(AdapterView<?> adapterView) {
            }
        });
    }

    private void setupRegularGoalView() {
        binding.editTextTargetAmount.setVisibility(View.GONE);
        binding.buttonDatePicker.setVisibility(View.GONE);
        binding.buttonClearDate.setVisibility(View.GONE);
        binding.switchCompatIsDebt.setVisibility(View.GONE);
    }

    private void setupAmountGoalView() {
        binding.editTextTargetAmount.setVisibility(View.VISIBLE);
        binding.buttonDatePicker.setVisibility(View.GONE);
        binding.buttonClearDate.setVisibility(View.GONE);
        binding.switchCompatIsDebt.setVisibility(View.VISIBLE);
    }

    private void setupTimeGoalView() {
        binding.editTextTargetAmount.setVisibility(View.VISIBLE);
        binding.buttonDatePicker.setVisibility(View.VISIBLE);
        binding.buttonClearDate.setVisibility(View.GONE);
        binding.switchCompatIsDebt.setVisibility(View.GONE);
    }

    private void showDatePickerDialog() {
        Calendar calendar = Calendar.getInstance();
        int year = calendar.get(Calendar.YEAR);
        int month = calendar.get(Calendar.MONTH);
        int day = calendar.get(Calendar.DAY_OF_MONTH);

        DatePickerDialog datePickerDialog = new DatePickerDialog(this,
                (view, year1, monthOfYear, dayOfMonth) -> {
                    Calendar selectedCalendar = Calendar.getInstance();
                    selectedCalendar.set(year1, monthOfYear, dayOfMonth);
                    setTargetDate(selectedCalendar.getTime());

                    binding.buttonClearDate.setVisibility(View.VISIBLE);
                }, year, month, day);

        datePickerDialog.show();
    }

    private void showColorPickerDialog() {
        new ColorPickerDialog.Builder(this)
                .setTitle("Выберите цвет")
                .setColorShape(ColorShape.SQAURE)
                .setDefaultColor(selectedColor)
                .setColorListener((color, colorHex) -> {
                    setSelectedColor(color);
                })
                .show();
    }

    private void saveGoal() {
        if (TextUtils.isEmpty(binding.editTextTitle.getText().toString().trim())) {
            binding.editTextTitle.setError("Введите название цели");
            binding.editTextTitle.requestFocus();
            return;
        }

        GoalEntity goal = new GoalEntity();

        goal.setId(Id.createIfNull(editingGoalId));
        goal.setTitle(binding.editTextTitle.getText().toString().trim());
        goal.setDescription(Objects.requireNonNull(binding.editTextDescription.getText()).toString().trim());


        goal.setTargetAmount(binding.editTextTargetAmount.getAmount());

        var currentAmount = binding.editTextCurrentAmount.getAmount();
        goal.setCurrentAmount(currentAmount != null ? currentAmount : 0.0);

        goal.setTargetDate(targetDate);
        goal.setColor(selectedColor);
        goal.setGoalUrl(Objects.requireNonNull(binding.editTextGoalUrl.getText()).toString().trim());
        goal.setParentId(parentId);
        goal.setOrderPosition(orderPosition);
        goal.setDebt(binding.switchCompatIsDebt.isChecked());
        goal.setType(goalType);

        if (editingGoalId != null) {
            goalViewModel.updateGoal(Mapper.fromEntity(goal));
            goalUpdated(this);
        } else {
            goalViewModel.createGoal(Mapper.fromEntity(goal));
            goalCreated(this);
        }

        finish();
    }

    private void loadGoalData() {
        if (editingGoalId == null) return;

        goalViewModel.getGoalById(editingGoalId).observe(this, goal -> {
            if (goal == null) {
                return;
            }

            binding.editTextTitle.setText(goal.getTitle());
            binding.editTextDescription.setText(goal.getDescription());
            binding.editTextCurrentAmount.setAmount(goal.getCurrentAmount());

            if (goal instanceof FixedAmountGoal amountGoal) {
                binding.editTextTargetAmount.setAmount(amountGoal.getTargetAmount());
                binding.switchCompatIsDebt.setChecked(amountGoal.getDebt());
            }

            if (goal instanceof TimeLimitedGoal timeGoal) {
                binding.editTextTargetAmount.setAmount(timeGoal.getTargetAmount());
                setTargetDate(timeGoal.getTargetDate());
            }

            if (goal.getGoalUrl() != null) {
                binding.editTextGoalUrl.setText(goal.getGoalUrl());
            }

//            if (goal.getColor() != null) {
//                setSelectedColor(goal.getColor());
//            }

            parentId = goal.getParentId();
            setGoalType(goal.getType());
        });
    }

    private void setGoalType(String type) {
        int position = switch (type) {
            case "AMOUNT" -> 1;
            case "TIME" -> 2;
            case "DIRECTORY" -> 3;
            default -> 0;
        };
        binding.spinnerGoalType.setSelection(position);
        goalType = type;
    }

    private void observeViewModel() {
        goalViewModel.getErrorMessage().observe(this, errorMessage -> {
            if (errorMessage != null) {
                display(this, errorMessage);
                goalViewModel.clearError();
            }
        });
    }

    public void setTargetDate(Date date) {
        targetDate = date;
        if (targetDate != null) {
            binding.buttonDatePicker.setText(formatDate(targetDate));
            binding.buttonClearDate.setVisibility(View.VISIBLE);
        } else {
            binding.buttonDatePicker.setText("Выбрать дату");
            binding.buttonClearDate.setVisibility(View.GONE);
        }
    }

    public void setSelectedColor(int color) {
        selectedColor = color;
        binding.imageViewColorPreview.setBackgroundColor(selectedColor);
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }
}