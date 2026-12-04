package com.nuitinfo.explorer.repository;

import com.nuitinfo.explorer.domain.entity.AlertEntity;
import com.nuitinfo.explorer.domain.enums.AlertSeverity;
import com.nuitinfo.explorer.domain.enums.AlertType;
import com.nuitinfo.explorer.domain.enums.AlertWorkflowStatus;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AlertRepository extends JpaRepository<AlertEntity, UUID> {
    List<AlertEntity> findByExpeditionIdOrderByCreatedAtDesc(UUID expeditionId);
    List<AlertEntity> findByExpeditionIdAndStatus(UUID expeditionId, AlertWorkflowStatus status);
    Optional<AlertEntity> findFirstByExpeditionIdAndRuleIdAndCreatedAtAfterOrderByCreatedAtDesc(
            UUID expeditionId, String ruleId, Instant after);

    List<AlertEntity> findByExpeditionIdAndSeverityAndStatusAndTypeOrderByCreatedAtDesc(
            UUID expeditionId, AlertSeverity severity, AlertWorkflowStatus status, AlertType type);
}
