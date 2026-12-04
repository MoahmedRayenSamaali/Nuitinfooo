package com.nuitinfo.explorer.domain.entity;

import com.nuitinfo.explorer.domain.enums.ActivityLevel;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "health_measurements")
public class HealthMeasurementEntity extends BaseEntity {

    @Column(name = "expedition_id", nullable = false)
    private UUID expeditionId;

    @Column(name = "heart_rate_bpm", nullable = false)
    private Integer heartRateBpm;

    @Column(name = "body_temp_c")
    private Double bodyTempC;

    @Enumerated(EnumType.STRING)
    @Column(name = "activity_level", nullable = false, length = 16)
    private ActivityLevel activityLevel;

    @Column(name = "hydration_estimate_pct")
    private Integer hydrationEstimatePct;

    @Column(name = "fatigue_level")
    private Integer fatigueLevel;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "jsonb")
    private List<String> symptoms;

    @Column(columnDefinition = "TEXT")
    private String notes;

    @Column(name = "recorded_at", nullable = false)
    private Instant recordedAt;

    public UUID getExpeditionId() {
        return expeditionId;
    }

    public void setExpeditionId(UUID expeditionId) {
        this.expeditionId = expeditionId;
    }

    public Integer getHeartRateBpm() {
        return heartRateBpm;
    }

    public void setHeartRateBpm(Integer heartRateBpm) {
        this.heartRateBpm = heartRateBpm;
    }

    public Double getBodyTempC() {
        return bodyTempC;
    }

    public void setBodyTempC(Double bodyTempC) {
        this.bodyTempC = bodyTempC;
    }

    public ActivityLevel getActivityLevel() {
        return activityLevel;
    }

    public void setActivityLevel(ActivityLevel activityLevel) {
        this.activityLevel = activityLevel;
    }

    public Integer getHydrationEstimatePct() {
        return hydrationEstimatePct;
    }

    public void setHydrationEstimatePct(Integer hydrationEstimatePct) {
        this.hydrationEstimatePct = hydrationEstimatePct;
    }

    public Integer getFatigueLevel() {
        return fatigueLevel;
    }

    public void setFatigueLevel(Integer fatigueLevel) {
        this.fatigueLevel = fatigueLevel;
    }

    public List<String> getSymptoms() {
        return symptoms;
    }

    public void setSymptoms(List<String> symptoms) {
        this.symptoms = symptoms;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }

    public Instant getRecordedAt() {
        return recordedAt;
    }

    public void setRecordedAt(Instant recordedAt) {
        this.recordedAt = recordedAt;
    }
}
