package com.nuitinfo.explorer.domain.entity;

import com.nuitinfo.explorer.domain.enums.ResourceCategory;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.util.UUID;

@Entity
@Table(name = "resources")
public class ResourceItemEntity extends BaseEntity {

    @Column(name = "expedition_id", nullable = false)
    private UUID expeditionId;

    @Column(nullable = false, length = 120)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 24)
    private ResourceCategory category;

    @Column(nullable = false)
    private Double quantity;

    @Column(name = "max_quantity", nullable = false)
    private Double maxQuantity;

    @Column(name = "min_threshold", nullable = false)
    private Double minThreshold;

    @Column(nullable = false, length = 24)
    private String unit;

    @Column(name = "daily_consumption", nullable = false)
    private Double dailyConsumption;

    @Column(name = "assumption_note", nullable = false, columnDefinition = "TEXT")
    private String assumptionNote;

    public UUID getExpeditionId() {
        return expeditionId;
    }

    public void setExpeditionId(UUID expeditionId) {
        this.expeditionId = expeditionId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public ResourceCategory getCategory() {
        return category;
    }

    public void setCategory(ResourceCategory category) {
        this.category = category;
    }

    public Double getQuantity() {
        return quantity;
    }

    public void setQuantity(Double quantity) {
        this.quantity = quantity;
    }

    public Double getMaxQuantity() {
        return maxQuantity;
    }

    public void setMaxQuantity(Double maxQuantity) {
        this.maxQuantity = maxQuantity;
    }

    public Double getMinThreshold() {
        return minThreshold;
    }

    public void setMinThreshold(Double minThreshold) {
        this.minThreshold = minThreshold;
    }

    public String getUnit() {
        return unit;
    }

    public void setUnit(String unit) {
        this.unit = unit;
    }

    public Double getDailyConsumption() {
        return dailyConsumption;
    }

    public void setDailyConsumption(Double dailyConsumption) {
        this.dailyConsumption = dailyConsumption;
    }

    public String getAssumptionNote() {
        return assumptionNote;
    }

    public void setAssumptionNote(String assumptionNote) {
        this.assumptionNote = assumptionNote;
    }
}
