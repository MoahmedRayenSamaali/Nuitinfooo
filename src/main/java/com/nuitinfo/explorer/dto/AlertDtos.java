package com.nuitinfo.explorer.dto;

import com.nuitinfo.explorer.domain.enums.AlertSeverity;
import com.nuitinfo.explorer.domain.enums.AlertType;
import com.nuitinfo.explorer.domain.enums.AlertWorkflowStatus;
import com.nuitinfo.explorer.domain.enums.EntitySource;
import com.nuitinfo.explorer.domain.enums.RuleOperator;
import com.nuitinfo.explorer.domain.enums.SyncState;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class AlertDtos {

    private AlertDtos() {}

    public record AlertDto(
            UUID id,
            Instant createdAt,
            Instant updatedAt,
            EntitySource source,
            SyncState syncState,
            String ruleId,
            AlertType type,
            AlertSeverity severity,
            AlertWorkflowStatus status,
            String title,
            String message,
            String recommendedAction,
            String sourceLabel,
            Instant acknowledgedAt,
            Instant resolvedAt
    ) {}

    public record CreateAlertRequest(
            UUID id,
            EntitySource source,
            String ruleId,
            @NotNull AlertType type,
            @NotNull AlertSeverity severity,
            AlertWorkflowStatus status,
            @NotBlank String title,
            @NotBlank String message,
            String recommendedAction,
            @NotBlank String sourceLabel
    ) {}

    public record RuleConditionLeafDto(
            String field,
            RuleOperator op,
            Object value
    ) {}

    public record RuleConditionGroupDto(
            List<RuleConditionLeafDto> all,
            List<RuleConditionLeafDto> any
    ) {}

    public record AlertRuleDto(
            String id,
            AlertSeverity level,
            AlertType type,
            String title,
            RuleConditionGroupDto conditions,
            String message,
            String recommendedAction
    ) {}
}
