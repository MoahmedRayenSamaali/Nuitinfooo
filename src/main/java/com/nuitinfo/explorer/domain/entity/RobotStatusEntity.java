package com.nuitinfo.explorer.domain.entity;

import com.nuitinfo.explorer.domain.enums.Qrx16AssistanceState;
import com.nuitinfo.explorer.domain.enums.RobotOperationalStatus;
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
@Table(name = "robots")
public class RobotStatusEntity extends BaseEntity {

    @Column(name = "expedition_id", nullable = false)
    private UUID expeditionId;

    @Column(name = "robot_name", nullable = false, unique = true, length = 32)
    private String robotName;

    @Column(nullable = false, length = 160)
    private String role;

    @Column(name = "battery_pct", nullable = false)
    private Integer batteryPct;

    @Enumerated(EnumType.STRING)
    @Column(name = "operational_status", nullable = false, length = 16)
    private RobotOperationalStatus operationalStatus = RobotOperationalStatus.NOMINAL;

    @Column(name = "last_communication_at", nullable = false)
    private Instant lastCommunicationAt;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "available_sensors", nullable = false, columnDefinition = "jsonb")
    private List<String> availableSensors = new ArrayList<>();

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(nullable = false, columnDefinition = "jsonb")
    private List<String> warnings = new ArrayList<>();

    @Column(name = "snake_detection_note", columnDefinition = "TEXT")
    private String snakeDetectionNote;

    @Enumerated(EnumType.STRING)
    @Column(name = "assistance_state", nullable = false, length = 16)
    private Qrx16AssistanceState assistanceState = Qrx16AssistanceState.IDLE;

    public UUID getExpeditionId() {
        return expeditionId;
    }

    public void setExpeditionId(UUID expeditionId) {
        this.expeditionId = expeditionId;
    }

    public String getRobotName() {
        return robotName;
    }

    public void setRobotName(String robotName) {
        this.robotName = robotName;
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }

    public Integer getBatteryPct() {
        return batteryPct;
    }

    public void setBatteryPct(Integer batteryPct) {
        this.batteryPct = batteryPct;
    }

    public RobotOperationalStatus getOperationalStatus() {
        return operationalStatus;
    }

    public void setOperationalStatus(RobotOperationalStatus operationalStatus) {
        this.operationalStatus = operationalStatus;
    }

    public Instant getLastCommunicationAt() {
        return lastCommunicationAt;
    }

    public void setLastCommunicationAt(Instant lastCommunicationAt) {
        this.lastCommunicationAt = lastCommunicationAt;
    }

    public List<String> getAvailableSensors() {
        return availableSensors;
    }

    public void setAvailableSensors(List<String> availableSensors) {
        this.availableSensors = availableSensors;
    }

    public List<String> getWarnings() {
        return warnings;
    }

    public void setWarnings(List<String> warnings) {
        this.warnings = warnings;
    }

    public String getSnakeDetectionNote() {
        return snakeDetectionNote;
    }

    public void setSnakeDetectionNote(String snakeDetectionNote) {
        this.snakeDetectionNote = snakeDetectionNote;
    }

    public Qrx16AssistanceState getAssistanceState() {
        return assistanceState;
    }

    public void setAssistanceState(Qrx16AssistanceState assistanceState) {
        this.assistanceState = assistanceState;
    }
}
