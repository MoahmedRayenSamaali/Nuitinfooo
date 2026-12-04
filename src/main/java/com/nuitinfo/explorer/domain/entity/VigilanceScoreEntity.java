package com.nuitinfo.explorer.domain.entity;

import com.nuitinfo.explorer.domain.enums.EntitySource;
import jakarta.persistence.Column;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "vigilance_scores")
public class VigilanceScoreEntity extends BaseEntity {

    @Column(name = "expedition_id", nullable = false)
    private UUID expeditionId;

    @Column(nullable = false)
    private Integer score;

    @Embedded
    private VigilanceComponents components;

    @Column(nullable = false)
    private Instant timestamp;

    @Column(name = "immobility_detected", nullable = false)
    private boolean immobilityDetected = false;

    @Column(name = "immobility_minutes")
    private Integer immobilityMinutes;

    @Column(name = "source_label", nullable = false, length = 120)
    private String sourceLabel;

    @Enumerated(EnumType.STRING)
    @Column(name = "origin_source", nullable = false, length = 16)
    private EntitySource originSource = EntitySource.MOBILE;

    public UUID getExpeditionId() {
        return expeditionId;
    }

    public void setExpeditionId(UUID expeditionId) {
        this.expeditionId = expeditionId;
    }

    public Integer getScore() {
        return score;
    }

    public void setScore(Integer score) {
        this.score = score;
    }

    public VigilanceComponents getComponents() {
        return components;
    }

    public void setComponents(VigilanceComponents components) {
        this.components = components;
    }

    public Instant getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(Instant timestamp) {
        this.timestamp = timestamp;
    }

    public boolean isImmobilityDetected() {
        return immobilityDetected;
    }

    public void setImmobilityDetected(boolean immobilityDetected) {
        this.immobilityDetected = immobilityDetected;
    }

    public Integer getImmobilityMinutes() {
        return immobilityMinutes;
    }

    public void setImmobilityMinutes(Integer immobilityMinutes) {
        this.immobilityMinutes = immobilityMinutes;
    }

    public String getSourceLabel() {
        return sourceLabel;
    }

    public void setSourceLabel(String sourceLabel) {
        this.sourceLabel = sourceLabel;
    }

    public EntitySource getOriginSource() {
        return originSource;
    }

    public void setOriginSource(EntitySource originSource) {
        this.originSource = originSource;
    }
}
