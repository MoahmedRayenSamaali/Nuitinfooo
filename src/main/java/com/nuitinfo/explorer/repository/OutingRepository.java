package com.nuitinfo.explorer.repository;

import com.nuitinfo.explorer.domain.entity.OutingEntity;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OutingRepository extends JpaRepository<OutingEntity, UUID> {
    List<OutingEntity> findByExpeditionIdOrderByCreatedAtDesc(UUID expeditionId);
}
