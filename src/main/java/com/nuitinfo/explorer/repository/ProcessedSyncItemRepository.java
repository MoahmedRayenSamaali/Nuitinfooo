package com.nuitinfo.explorer.repository;

import com.nuitinfo.explorer.domain.entity.ProcessedSyncItemEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProcessedSyncItemRepository extends JpaRepository<ProcessedSyncItemEntity, String> {
}
