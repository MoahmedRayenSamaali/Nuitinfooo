package com.nuitinfo.explorer.repository;

import com.nuitinfo.explorer.domain.entity.GeoPositionEntity;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface GeoPositionRepository extends JpaRepository<GeoPositionEntity, UUID> {
    List<GeoPositionEntity> findByExpeditionIdOrderByRecordedAtDesc(UUID expeditionId);
    List<GeoPositionEntity> findByExpeditionIdAndRecordedAtAfterOrderByRecordedAtDesc(UUID expeditionId, Instant since);
    List<GeoPositionEntity> findByExpeditionIdAndEntityIdOrderByRecordedAtDesc(UUID expeditionId, String entityId);
    List<GeoPositionEntity> findByExpeditionIdAndEntityIdAndRecordedAtAfterOrderByRecordedAtDesc(
            UUID expeditionId, String entityId, Instant since);
    Optional<GeoPositionEntity> findFirstByExpeditionIdAndEntityIdOrderByRecordedAtDesc(UUID expeditionId, String entityId);
}
