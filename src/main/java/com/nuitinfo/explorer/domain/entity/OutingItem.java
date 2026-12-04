package com.nuitinfo.explorer.domain.entity;

import com.nuitinfo.explorer.domain.enums.ResourceCategory;

public class OutingItem {
    private String id;
    private String label;
    private ResourceCategory category;
    private Double recommendedQuantity;
    private String unit;
    private boolean checked;
    private String indicativeNote;

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getLabel() {
        return label;
    }

    public void setLabel(String label) {
        this.label = label;
    }

    public ResourceCategory getCategory() {
        return category;
    }

    public void setCategory(ResourceCategory category) {
        this.category = category;
    }

    public Double getRecommendedQuantity() {
        return recommendedQuantity;
    }

    public void setRecommendedQuantity(Double recommendedQuantity) {
        this.recommendedQuantity = recommendedQuantity;
    }

    public String getUnit() {
        return unit;
    }

    public void setUnit(String unit) {
        this.unit = unit;
    }

    public boolean isChecked() {
        return checked;
    }

    public void setChecked(boolean checked) {
        this.checked = checked;
    }

    public String getIndicativeNote() {
        return indicativeNote;
    }

    public void setIndicativeNote(String indicativeNote) {
        this.indicativeNote = indicativeNote;
    }
}
