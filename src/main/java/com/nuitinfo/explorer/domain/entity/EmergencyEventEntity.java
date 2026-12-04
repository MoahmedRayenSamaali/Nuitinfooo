package com.nuitinfo.explorer.domain.entity;

import com.nuitinfo.explorer.domain.enums.SosState;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "emergency_events")
public class EmergencyEventEntity extends BaseEntity {

    @Column(name = "expedition_id", nullable = false)
    private UUID expeditionId;

    @Enumerated(EnumType.STRING)
    @Column(name = "sos_state", nullable = false, length = 24)
    private SosState sosState = SosState.TRANSMITTED;

    @Column(nullable = false)
    private Double latitude;

    @Column(nullable = false)
    private Double longitude;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String reason;

    @Column(name = "activated_at", nullable = false)
    private Instant activatedAt;

    @Column(name = "transmitted_at")
    private Instant transmittedAt;

    @Column(name = "acknowledged_at")
    private Instant acknowledgedAt;

    @Column(name = "acknowledged_by", length = 120)
    private String acknowledgedBy;

    public UUID getExpeditionId() {
        return expeditionId;
    }

    public void setExpeditionId(UUID expeditionId) {
        this.expeditionId = expeditionId;
    }

    public SosState getSosState() {
        return sosState;
    }

    public void setSosState(SosState sosState) {
        this.sosState = sosState;
    }

    public Double getLatitude() {
        return latitude;
    }

    public void setLatitude(Double latitude) {
        this.latitude = latitude;
    }

    public Double getLongitude() {
        return longitude;
    }

    public void setLongitude(Double longitude) {
        this.longitude = longitude;
    }

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }

    public Instant getActivatedAt() {
        return activatedAt;
    }

    public void setActivatedAt(Instant activatedAt) {
        this.activatedAt = activatedAt;
    }

    public Instant getTransmittedAt() {
        return transmittedAt;
    }

    public void setTransmittedAt(Instant transmittedAt) {
        this.transmittedAt = transmittedAt;
    }

    public Instant getAcknowledgedAt() {
        return acknowledgedAt;
    }

    public void setAcknowledgedAt(Instant acknowledgedAt) {
        this.acknowledgedAt = acknowledgedAt;
    }

    public String getAcknowledgedBy() {
        return acknowledgedBy;
    }

    public void setAcknowledgedBy(String acknowledgedBy) {
        this.acknowledgedBy = acknowledgedBy;
    }
}
