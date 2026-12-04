package com.nuitinfo.explorer.domain.entity;

import com.nuitinfo.explorer.domain.enums.OutingDifficulty;
import com.nuitinfo.explorer.domain.enums.OutingMode;
import com.nuitinfo.explorer.domain.enums.OutingStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "outings")
public class OutingEntity extends BaseEntity {

    @Column(name = "expedition_id", nullable = false)
    private UUID expeditionId;

    @Column(nullable = false, length = 160)
    private String title;

    @Column(name = "duration_hours", nullable = false)
    private Integer durationHours;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private OutingDifficulty difficulty;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private OutingMode mode;

    @Column(name = "expected_temp_c", nullable = false)
    private Double expectedTempC;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private OutingStatus status = OutingStatus.PLANNED;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "pack_items", nullable = false, columnDefinition = "jsonb")
    private List<OutingItem> packItems = new ArrayList<>();

    @Column(name = "equipment_ready", nullable = false)
    private boolean equipmentReady = false;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "blocking_issues", nullable = false, columnDefinition = "jsonb")
    private List<String> blockingIssues = new ArrayList<>();

    @Column(name = "started_at")
    private Instant startedAt;

    public UUID getExpeditionId() {
        return expeditionId;
    }

    public void setExpeditionId(UUID expeditionId) {
        this.expeditionId = expeditionId;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public Integer getDurationHours() {
        return durationHours;
    }

    public void setDurationHours(Integer durationHours) {
        this.durationHours = durationHours;
    }

    public OutingDifficulty getDifficulty() {
        return difficulty;
    }

    public void setDifficulty(OutingDifficulty difficulty) {
        this.difficulty = difficulty;
    }

    public OutingMode getMode() {
        return mode;
    }

    public void setMode(OutingMode mode) {
        this.mode = mode;
    }

    public Double getExpectedTempC() {
        return expectedTempC;
    }

    public void setExpectedTempC(Double expectedTempC) {
        this.expectedTempC = expectedTempC;
    }

    public OutingStatus getStatus() {
        return status;
    }

    public void setStatus(OutingStatus status) {
        this.status = status;
    }

    public List<OutingItem> getPackItems() {
        return packItems;
    }

    public void setPackItems(List<OutingItem> packItems) {
        this.packItems = packItems;
    }

    public boolean isEquipmentReady() {
        return equipmentReady;
    }

    public void setEquipmentReady(boolean equipmentReady) {
        this.equipmentReady = equipmentReady;
    }

    public List<String> getBlockingIssues() {
        return blockingIssues;
    }

    public void setBlockingIssues(List<String> blockingIssues) {
        this.blockingIssues = blockingIssues;
    }

    public Instant getStartedAt() {
        return startedAt;
    }

    public void setStartedAt(Instant startedAt) {
        this.startedAt = startedAt;
    }
}
