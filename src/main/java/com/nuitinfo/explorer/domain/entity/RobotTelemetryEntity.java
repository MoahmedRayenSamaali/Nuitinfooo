package com.nuitinfo.explorer.domain.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "robot_telemetry")
public class RobotTelemetryEntity extends BaseEntity {

    @Column(name = "expedition_id", nullable = false)
    private UUID expeditionId;

    @Column(name = "robot_name", nullable = false, length = 32)
    private String robotName;

    @Column(name = "battery_pct", nullable = false)
    private Integer batteryPct;

    @Column(name = "speed_kmh", nullable = false)
    private Double speedKmh;

    @Column(name = "internal_temp_c", nullable = false)
    private Double internalTempC;

    @Column(name = "signal_strength_pct", nullable = false)
    private Integer signalStrengthPct;

    @Column(nullable = false, length = 120)
    private String sector;

    @Column(name = "snake_alert_detected")
    private Boolean snakeAlertDetected;

    @Column(name = "recorded_at", nullable = false)
    private Instant recordedAt;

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

    public Integer getBatteryPct() {
        return batteryPct;
    }

    public void setBatteryPct(Integer batteryPct) {
        this.batteryPct = batteryPct;
    }

    public Double getSpeedKmh() {
        return speedKmh;
    }

    public void setSpeedKmh(Double speedKmh) {
        this.speedKmh = speedKmh;
    }

    public Double getInternalTempC() {
        return internalTempC;
    }

    public void setInternalTempC(Double internalTempC) {
        this.internalTempC = internalTempC;
    }

    public Integer getSignalStrengthPct() {
        return signalStrengthPct;
    }

    public void setSignalStrengthPct(Integer signalStrengthPct) {
        this.signalStrengthPct = signalStrengthPct;
    }

    public String getSector() {
        return sector;
    }

    public void setSector(String sector) {
        this.sector = sector;
    }

    public Boolean getSnakeAlertDetected() {
        return snakeAlertDetected;
    }

    public void setSnakeAlertDetected(Boolean snakeAlertDetected) {
        this.snakeAlertDetected = snakeAlertDetected;
    }

    public Instant getRecordedAt() {
        return recordedAt;
    }

    public void setRecordedAt(Instant recordedAt) {
        this.recordedAt = recordedAt;
    }
}
