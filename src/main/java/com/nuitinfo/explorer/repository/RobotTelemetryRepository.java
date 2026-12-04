package com.nuitinfo.explorer.repository;

import com.nuitinfo.explorer.domain.entity.RobotTelemetryEntity;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RobotTelemetryRepository extends JpaRepository<RobotTelemetryEntity, UUID> {
    List<RobotTelemetryEntity> findByExpeditionIdOrderByRecordedAtDesc(UUID expeditionId, Pageable pageable);
    List<RobotTelemetryEntity> findByExpeditionIdAndRobotNameOrderByRecordedAtDesc(
            UUID expeditionId, String robotName, Pageable pageable);
    Optional<RobotTelemetryEntity> findFirstByExpeditionIdAndRobotNameOrderByRecordedAtDesc(
            UUID expeditionId, String robotName);
}
