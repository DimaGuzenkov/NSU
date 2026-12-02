package com.example.piggybankpro.data.local.goals;

import androidx.annotation.NonNull;

import com.example.piggybankpro.data.local.entities.GoalEntity;
import com.example.piggybankpro.data.local.entities.Id;

import java.util.Date;

public class Goal {
    @NonNull
    private Id id = new Id();
    @NonNull
    private String title;
    private String description;
    @NonNull
    protected Double currentAmount = 0.0;
    private Date createdAt;
    protected Date updatedAt;
    private String goalUrl;
    private Id parentId;
    @NonNull
    private Integer orderPosition = 0;
    private Boolean canBeAmountSource = true;
    @NonNull
    protected String type = "REGULAR";

    public Goal(@NonNull String title) {
        this.title = title;
        this.createdAt = new Date();
        this.updatedAt = new Date();
    }

    public Goal(GoalEntity goalEntity) {
        id = goalEntity.getId();
        title = goalEntity.getTitle();
        description = goalEntity.getDescription();
        currentAmount = goalEntity.getCurrentAmount();
        createdAt = goalEntity.getCreatedAt();
        updatedAt = goalEntity.getUpdatedAt();
        goalUrl = goalEntity.getGoalUrl();
        parentId = goalEntity.getParentId();
        orderPosition = goalEntity.getOrderPosition();
        canBeAmountSource = goalEntity.getCanBeAmountSource();
        type = goalEntity.getType();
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

    @NonNull
    public Double getCurrentAmount() {
        return currentAmount;
    }

    public void setCurrentAmount(Double currentAmount) {
        this.currentAmount = currentAmount;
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
        this.orderPosition = orderPosition;
        this.updatedAt = new Date();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Goal that = (Goal) o;
        return id.equals(that.id);
    }

    @Override
    public int hashCode() {
        return id.hashCode();
    }

    public boolean isReal() {
        return !id.id().isEmpty();
    }

    @NonNull
    public String getType() {
        return type;
    }

    public Boolean getCanBeAmountSource() {
        return canBeAmountSource;
    }

    public void setCanBeAmountSource(Boolean canBeAmountSource) {
        this.canBeAmountSource = canBeAmountSource;
        updatedAt = new Date();
    }
}
