package com.nuitinfo.explorer.repository;

import com.nuitinfo.explorer.domain.entity.RobotStatusEntity;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RobotStatusRepository extends JpaRepository<RobotStatusEntity, UUID> {
    List<RobotStatusEntity> findByExpeditionIdOrderByRobotNameAsc(UUID expeditionId);
    Optional<RobotStatusEntity> findByExpeditionIdAndRobotName(UUID expeditionId, String robotName);
}
