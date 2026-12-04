package com.nuitinfo.explorer.repository;

import com.nuitinfo.explorer.domain.entity.HealthMeasurementEntity;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface HealthMeasurementRepository extends JpaRepository<HealthMeasurementEntity, UUID> {
    List<HealthMeasurementEntity> findByExpeditionIdOrderByRecordedAtDesc(UUID expeditionId);
    Optional<HealthMeasurementEntity> findFirstByExpeditionIdOrderByRecordedAtDesc(UUID expeditionId);
}
