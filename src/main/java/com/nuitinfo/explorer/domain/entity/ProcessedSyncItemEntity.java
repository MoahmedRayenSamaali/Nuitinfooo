package com.nuitinfo.explorer.domain.entity;

import com.nuitinfo.explorer.domain.enums.SyncQueueAction;
import com.nuitinfo.explorer.domain.enums.SyncQueueEntityType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "processed_sync_items")
public class ProcessedSyncItemEntity {

    @Id
    @Column(name = "queue_item_id", nullable = false, length = 128)
    private String queueItemId;

    @Enumerated(EnumType.STRING)
    @Column(name = "entity_type", nullable = false, length = 32)
    private SyncQueueEntityType entityType;

    @Column(name = "entity_id", nullable = false, length = 64)
    private String entityId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private SyncQueueAction action;

    @Column(name = "processed_at", nullable = false)
    private Instant processedAt;

    public ProcessedSyncItemEntity() {}

    public ProcessedSyncItemEntity(String queueItemId, SyncQueueEntityType entityType,
                                   String entityId, SyncQueueAction action, Instant processedAt) {
        this.queueItemId = queueItemId;
        this.entityType = entityType;
        this.entityId = entityId;
        this.action = action;
        this.processedAt = processedAt;
    }

    public String getQueueItemId() {
        return queueItemId;
    }

    public void setQueueItemId(String queueItemId) {
        this.queueItemId = queueItemId;
    }

    public SyncQueueEntityType getEntityType() {
        return entityType;
    }

    public void setEntityType(SyncQueueEntityType entityType) {
        this.entityType = entityType;
    }

    public String getEntityId() {
        return entityId;
    }

    public void setEntityId(String entityId) {
        this.entityId = entityId;
    }

    public SyncQueueAction getAction() {
        return action;
    }

    public void setAction(SyncQueueAction action) {
        this.action = action;
    }

    public Instant getProcessedAt() {
        return processedAt;
    }

    public void setProcessedAt(Instant processedAt) {
        this.processedAt = processedAt;
    }
}
