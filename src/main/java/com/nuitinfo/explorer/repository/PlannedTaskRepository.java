package com.nuitinfo.explorer.repository;

import com.nuitinfo.explorer.domain.entity.PlannedTaskEntity;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PlannedTaskRepository extends JpaRepository<PlannedTaskEntity, UUID> {
    List<PlannedTaskEntity> findByExpeditionIdOrderByDueAtAsc(UUID expeditionId);
}
