package com.example.piggybankpro.data.local.entities;

import androidx.annotation.NonNull;
import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Ignore;
import androidx.room.Index;
import androidx.room.PrimaryKey;
import androidx.room.TypeConverters;

import com.example.piggybankpro.data.local.converters.DateConverter;
import com.example.piggybankpro.data.local.converters.IdConverter;
import com.example.piggybankpro.data.local.goals.DirectoryGoal;
import com.example.piggybankpro.data.local.goals.FixedAmountGoal;
import com.example.piggybankpro.data.local.goals.Goal;
import com.example.piggybankpro.data.local.goals.TimeLimitedGoal;

import java.util.Date;
import java.util.UUID;

@Entity(
        tableName = "goals",
        foreignKeys = @ForeignKey(
                entity = GoalEntity.class,
                parentColumns = "id",
                childColumns = "parent_id",
                onDelete = ForeignKey.CASCADE,
                onUpdate = ForeignKey.CASCADE
        ),
        indices = {
                @Index(value = {"parent_id"}),
                @Index(value = {"target_date"})
        }
)
@TypeConverters({DateConverter.class, IdConverter.class})
public class GoalEntity {
    @PrimaryKey
    @NonNull
    @ColumnInfo(name = "id")
    private Id id = new Id();

    @ColumnInfo(name = "title", defaultValue = "Новая цель")
    @NonNull
    private String title = "Новая цель";

    @ColumnInfo(name = "description")
    private String description;

    @ColumnInfo(name = "target_amount")
    private Double targetAmount;

    @ColumnInfo(name = "current_amount", defaultValue = "0.0")
    @NonNull
    private Double currentAmount = 0.0;

    @ColumnInfo(name = "calculated_amount", defaultValue = "0.0")
    @NonNull
    private Double calculatedAmount = 0.0;

    @ColumnInfo(name = "currency", defaultValue = "RUB")
    private String currency = "RUB";

    @ColumnInfo(name = "target_date")
    private Date targetDate;

    @ColumnInfo(name = "created_at")
    private Date createdAt = new Date();

    @ColumnInfo(name = "updated_at")
    private Date updatedAt = new Date();

    @ColumnInfo(name = "color")
    private Integer color;

    @ColumnInfo(name = "goal_url")
    private String goalUrl;

    @ColumnInfo(name = "parent_id")
    private Id parentId;

    @ColumnInfo(name = "order_position", defaultValue = "0")
    @NonNull
    private Integer orderPosition = 0;

    @ColumnInfo(name = "is_completed", defaultValue = "0")
    private Boolean isCompleted = false;

    @ColumnInfo(name = "completed_date")
    private Date completedDate;

    @ColumnInfo(name ="is_debt", defaultValue = "0")
    private Boolean isDebt = false;

    @ColumnInfo(name = "can_be_amount_source", defaultValue = "1")
    @NonNull
    private Boolean canBeAmountSource = true;

    @ColumnInfo(name = "type", defaultValue = "REGULAR")
    @NonNull
    private String type = "REGULAR";

    @ColumnInfo(name = "debt_amount", defaultValue = "0.0")
    @NonNull
    private Double debtAmount = 0.0;

    @ColumnInfo(name = "debt_goals_count", defaultValue = "0")
    @NonNull
    private Integer debtGoalsCount = 0;

    @ColumnInfo(name = "other_goals_count", defaultValue = "0")
    @NonNull
    private Integer otherGoalsCount = 0;

    @ColumnInfo(name = "max_debt_amount_available", defaultValue = "0.0")
    @NonNull
    private Double maxDebtAmountAvailable = 0.0;

    public GoalEntity() {
    }

    @Ignore
    public GoalEntity(@NonNull String title) {
        this.title = title;
        this.createdAt = new Date();
        this.updatedAt = new Date();
    }

    @Ignore
    public GoalEntity(@NonNull String title, Double targetAmount, Date targetDate) {
        this.title = title;
        this.targetAmount = targetAmount;
        this.targetDate = targetDate;
        this.createdAt = new Date();
        this.updatedAt = new Date();
    }

    @Ignore
    public GoalEntity(@NonNull Goal goal) {
        setBase(goal);
    }

    @Ignore
    public GoalEntity(@NonNull DirectoryGoal goal) {
        setBase(goal);
        calculatedAmount = goal.getCalculatedAmount();
        debtAmount = goal.getDebtAmount();
        debtGoalsCount = goal.getDebtGoalsCount();
        otherGoalsCount = goal.getOtherGoalsCount();
        maxDebtAmountAvailable = goal.getMaxDebtAmountAvailable();
    }

    @Ignore
    public GoalEntity(@NonNull TimeLimitedGoal goal) {
        setBase(goal);
        targetDate = goal.getTargetDate();
        targetAmount = goal.getTargetAmount();
        isCompleted = goal.getIsCompleted();
        completedDate = goal.getCompletedDate();
    }

    @Ignore
    public GoalEntity(@NonNull FixedAmountGoal goal) {
        setBase(goal);
        targetAmount = goal.getTargetAmount();
        isCompleted = goal.getIsCompleted();
        completedDate = goal.getCompletedDate();
        isDebt = goal.getDebt();
    }

    private void setBase(Goal goal) {
        id = goal.getId();
        title = goal.getTitle();
        description = goal.getDescription();
        currentAmount = goal.getCurrentAmount();
        createdAt = goal.getCreatedAt();
        updatedAt = goal.getUpdatedAt();
        goalUrl = goal.getGoalUrl();
        parentId = goal.getParentId();
        orderPosition = goal.getOrderPosition();
        canBeAmountSource = goal.getCanBeAmountSource();
        type = goal.getType();
    }

    @NonNull
    public Id getId() {
        return id;
    }

    public void setId(@NonNull Id id) {
        this.id = id;
    }

    @NonNull
    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
        this.updatedAt = new Date();
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
        this.updatedAt = new Date();
    }

    public Double getTargetAmount() {
        return targetAmount;
    }

    public void setTargetAmount(Double targetAmount) {
        this.targetAmount = targetAmount;
        this.updatedAt = new Date();
    }

    @NonNull
    public Double getCurrentAmount() {
        return currentAmount;
    }

    public void setCurrentAmount(Double currentAmount) {
        this.currentAmount = currentAmount;
        this.updatedAt = new Date();

        if (targetAmount != null && currentAmount >= targetAmount) {
            this.isCompleted = true;
            this.completedDate = new Date();
        } else if (this.isCompleted) {
            this.isCompleted = false;
            this.completedDate = null;
        }
    }

    @NonNull
    public Double getCalculatedAmount() {
        return calculatedAmount;
    }

    public void setCalculatedAmount(@NonNull Double calculatedAmount) {
        this.calculatedAmount = calculatedAmount;
    }

    public String getCurrency() {
        return currency;
    }

    public void setCurrency(String currency) {
        this.currency = currency;
        this.updatedAt = new Date();
    }

    public Date getTargetDate() {
        return targetDate;
    }

    public void setTargetDate(Date targetDate) {
        this.targetDate = targetDate;
        this.updatedAt = new Date();
    }

    public Date getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Date createdAt) {
        this.createdAt = createdAt;
    }

    public Date getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(Date updatedAt) {
        this.updatedAt = updatedAt;
    }

    public Integer getColor() {
        return color;
    }

    public void setColor(Integer color) {
        this.color = color;
        this.updatedAt = new Date();
    }

    public String getGoalUrl() {
        return goalUrl;
    }

    public void setGoalUrl(String goalUrl) {
        this.goalUrl = goalUrl;
        this.updatedAt = new Date();
    }

    public Id getParentId() {
        return parentId;
    }

    public void setParentId(Id parentId) {
        this.parentId = parentId;
        this.updatedAt = new Date();
    }

    @NonNull
    public Integer getOrderPosition() {
        return orderPosition;
    }

    public void setOrderPosition(int orderPosition) {
//        if (orderPosition < 0) {
//            throw new IllegalArgumentException("Order position should be grater or equals zero");
//        }
        this.orderPosition = orderPosition;
        this.updatedAt = new Date();
    }

    public Boolean getIsCompleted() {
        return isCompleted;
    }

    public void setIsCompleted(Boolean completed) {
        isCompleted = completed;
        this.updatedAt = new Date();
        if (completed) {
            this.completedDate = new Date();
        } else {
            this.completedDate = null;
        }
    }

    public Date getCompletedDate() {
        return completedDate;
    }

    public void setCompletedDate(Date completedDate) {
        this.completedDate = completedDate;
        this.updatedAt = new Date();
    }

    public Double getProgressPercentage() {
        if (targetAmount == null || targetAmount == 0) {
            return null;
        }
        return (currentAmount / targetAmount) * 100;
    }

    public Long getDaysRemaining() {
        if (targetDate == null) {
            return null;
        }
        long diff = targetDate.getTime() - new Date().getTime();
        if (diff < 0) {
            return 0L;
        }

        return diff / (1000 * 60 * 60 * 24);
    }

    public Double getAmountNeeded() {
        if (targetAmount == null) {
            return null;
        }
        return Math.max(0, targetAmount - currentAmount);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        GoalEntity that = (GoalEntity) o;
        return id.equals(that.id);
    }

    @Override
    public int hashCode() {
        return id.hashCode();
    }

    public boolean isReal() {
        return !id.id().isEmpty();
    }

    public Boolean getDebt() {
        return isDebt;
    }

    public void setDebt(Boolean debt) {
        isDebt = debt;
    }

    @NonNull
    public Boolean getCanBeAmountSource() {
        return canBeAmountSource;
    }

    public void setCanBeAmountSource(@NonNull Boolean canBeAmountSource) {
        this.canBeAmountSource = canBeAmountSource;
    }

    @NonNull
    public String getType() {
        return type;
    }

    public void setType(@NonNull String type) {
        this.type = type;
    }

    @NonNull
    public Double getDebtAmount() {
        return debtAmount;
    }

    public void setDebtAmount(@NonNull Double debtAmount) {
        this.debtAmount = debtAmount;
    }

    @NonNull
    public Integer getDebtGoalsCount() {
        return debtGoalsCount;
    }

    public void setDebtGoalsCount(@NonNull Integer debtGoalsCount) {
        this.debtGoalsCount = debtGoalsCount;
    }

    @NonNull
    public Integer getOtherGoalsCount() {
        return otherGoalsCount;
    }

    public void setOtherGoalsCount(@NonNull Integer otherGoalsCount) {
        this.otherGoalsCount = otherGoalsCount;
    }

    @NonNull
    public Double getMaxDebtAmountAvailable() {
        return maxDebtAmountAvailable;
    }

    public void setMaxDebtAmountAvailable(@NonNull Double maxDebtAmountAvailable) {
        this.maxDebtAmountAvailable = maxDebtAmountAvailable;
    }
}