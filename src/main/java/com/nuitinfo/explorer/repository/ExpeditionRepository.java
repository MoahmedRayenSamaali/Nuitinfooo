package com.nuitinfo.explorer.repository;

import com.nuitinfo.explorer.domain.entity.ExpeditionEntity;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ExpeditionRepository extends JpaRepository<ExpeditionEntity, UUID> {
    Optional<ExpeditionEntity> findFirstByOrderByStartedAtDesc();
}
