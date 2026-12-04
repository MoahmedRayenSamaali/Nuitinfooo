package com.nuitinfo.explorer.repository;

import com.nuitinfo.explorer.domain.entity.VigilanceScoreEntity;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface VigilanceScoreRepository extends JpaRepository<VigilanceScoreEntity, UUID> {
    List<VigilanceScoreEntity> findByExpeditionIdOrderByTimestampDesc(UUID expeditionId, Pageable pageable);
    Optional<VigilanceScoreEntity> findFirstByExpeditionIdOrderByTimestampDesc(UUID expeditionId);
}
