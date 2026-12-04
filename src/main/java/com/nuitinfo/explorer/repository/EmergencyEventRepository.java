package com.nuitinfo.explorer.repository;

import com.nuitinfo.explorer.domain.entity.EmergencyEventEntity;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EmergencyEventRepository extends JpaRepository<EmergencyEventEntity, UUID> {
    List<EmergencyEventEntity> findByExpeditionIdOrderByActivatedAtDesc(UUID expeditionId);
}
