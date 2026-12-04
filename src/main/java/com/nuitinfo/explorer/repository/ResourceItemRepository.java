package com.nuitinfo.explorer.repository;

import com.nuitinfo.explorer.domain.entity.ResourceItemEntity;
import com.nuitinfo.explorer.domain.enums.ResourceCategory;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ResourceItemRepository extends JpaRepository<ResourceItemEntity, UUID> {
    List<ResourceItemEntity> findByExpeditionIdOrderByCategoryAscNameAsc(UUID expeditionId);
    List<ResourceItemEntity> findByExpeditionIdAndCategory(UUID expeditionId, ResourceCategory category);
}
