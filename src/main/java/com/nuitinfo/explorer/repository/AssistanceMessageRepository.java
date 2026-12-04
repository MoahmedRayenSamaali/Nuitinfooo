package com.nuitinfo.explorer.repository;

import com.nuitinfo.explorer.domain.entity.AssistanceMessageEntity;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AssistanceMessageRepository extends JpaRepository<AssistanceMessageEntity, UUID> {
    List<AssistanceMessageEntity> findByExpeditionIdOrderBySentAtAsc(UUID expeditionId);
}
