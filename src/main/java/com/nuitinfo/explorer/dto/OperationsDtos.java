package com.nuitinfo.explorer.dto;

import com.nuitinfo.explorer.domain.entity.OutingItem;
import com.nuitinfo.explorer.domain.entity.TaskChecklistStep;
import com.nuitinfo.explorer.domain.enums.EntitySource;
import com.nuitinfo.explorer.domain.enums.MessageDeliveryState;
import com.nuitinfo.explorer.domain.enums.OutingDifficulty;
import com.nuitinfo.explorer.domain.enums.OutingMode;
import com.nuitinfo.explorer.domain.enums.OutingStatus;
import com.nuitinfo.explorer.domain.enums.Qrx16AssistanceState;
import com.nuitinfo.explorer.domain.enums.ResourceCategory;
import com.nuitinfo.explorer.domain.enums.RobotOperationalStatus;
import com.nuitinfo.explorer.domain.enums.SenderRole;
import com.nuitinfo.explorer.domain.enums.SosState;
import com.nuitinfo.explorer.domain.enums.SyncState;
import com.nuitinfo.explorer.domain.enums.TaskCategory;
import com.nuitinfo.explorer.domain.enums.TaskPriority;
import com.nuitinfo.explorer.domain.enums.TaskRecurrence;
import com.nuitinfo.explorer.domain.enums.TaskStatus;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class OperationsDtos {

    private OperationsDtos() {}

    public record ResourceItemDto(
            UUID id,
            Instant createdAt,
            Instant updatedAt,
            EntitySource source,
            SyncState syncState,
            String name,
            ResourceCategory category,
            Double quantity,
            Double maxQuantity,
            Double minThreshold,
            String unit,
            Double dailyConsumption,
            String assumptionNote,
            Double autonomyHours,
            Double autonomyDays
    ) {}

    public record ConsumeResourceRequest(
            @NotNull @Positive Double delta
    ) {}

    public record OutingDto(
            UUID id,
            Instant createdAt,
            Instant updatedAt,
            EntitySource source,
            SyncState syncState,
            String title,
            Integer durationHours,
            OutingDifficulty difficulty,
            OutingMode mode,
            Double expectedTempC,
            OutingStatus status,
            List<OutingItem> packItems,
            boolean equipmentReady,
            List<String> blockingIssues,
            Instant startedAt
    ) {}

    public record CreateOutingRequest(
            UUID id,
            EntitySource source,
            @NotBlank String title,
            @NotNull @Min(1) @Max(12) Integer durationHours,
            @NotNull OutingDifficulty difficulty,
            @NotNull OutingMode mode,
            @NotNull Double expectedTempC,
            OutingStatus status,
            List<OutingItem> packItems,
            Boolean equipmentReady,
            List<String> blockingIssues
    ) {}

    public record PlannedTaskDto(
            UUID id,
            Instant createdAt,
            Instant updatedAt,
            EntitySource source,
            SyncState syncState,
            String title,
            TaskCategory category,
            TaskRecurrence recurrence,
            Instant dueAt,
            TaskStatus status,
            TaskPriority priority,
            List<TaskChecklistStep> steps,
            String proofNote,
            Instant completedAt
    ) {}

    public record CreateTaskRequest(
            UUID id,
            EntitySource source,
            @NotBlank @Size(min = 3) String title,
            @NotNull TaskCategory category,
            @NotNull TaskRecurrence recurrence,
            @NotNull Instant dueAt,
            TaskPriority priority,
            List<TaskChecklistStep> steps
    ) {}

    public record CompleteTaskRequest(
            String proofNote
    ) {}

    public record RobotStatusDto(
            UUID id,
            Instant createdAt,
            Instant updatedAt,
            EntitySource source,
            SyncState syncState,
            String robotName,
            String role,
            Integer batteryPct,
            RobotOperationalStatus operationalStatus,
            Instant lastCommunicationAt,
            List<String> availableSensors,
            List<String> warnings,
            String snakeDetectionNote,
            Qrx16AssistanceState assistanceState
    ) {}

    public record RobotTelemetryDto(
            UUID id,
            Instant createdAt,
            Instant updatedAt,
            EntitySource source,
            SyncState syncState,
            String robotName,
            Integer batteryPct,
            Double speedKmh,
            Double internalTempC,
            Integer signalStrengthPct,
            String sector,
            Boolean snakeAlertDetected,
            Instant recordedAt
    ) {}

    public record PushRobotTelemetryRequest(
            UUID id,
            EntitySource source,
            @NotNull @Min(0) @Max(100) Integer batteryPct,
            @NotNull @DecimalMin("0.0") Double speedKmh,
            @NotNull Double internalTempC,
            @NotNull @Min(0) @Max(100) Integer signalStrengthPct,
            @NotBlank String sector,
            Boolean snakeAlertDetected,
            Instant recordedAt
    ) {}

    public record EmergencyEventDto(
            UUID id,
            Instant createdAt,
            Instant updatedAt,
            EntitySource source,
            SyncState syncState,
            SosState sosState,
            Double latitude,
            Double longitude,
            String reason,
            Instant activatedAt,
            Instant transmittedAt,
            Instant acknowledgedAt,
            String acknowledgedBy
    ) {}

    public record ActivateSosRequest(
            UUID id,
            EntitySource source,
            @NotBlank String reason,
            @NotNull @DecimalMin("-90.0") @DecimalMax("90.0") Double latitude,
            @NotNull @DecimalMax("180.0") @DecimalMin("-180.0") Double longitude,
            Instant activatedAt
    ) {}

    public record AcknowledgeSosRequest(
            String acknowledgedBy
    ) {}

    public record AssistanceMessageDto(
            UUID id,
            Instant createdAt,
            Instant updatedAt,
            EntitySource source,
            SyncState syncState,
            SenderRole senderRole,
            String senderName,
            String content,
            MessageDeliveryState deliveryState,
            Instant sentAt
    ) {}

    public record SendMessageRequest(
            UUID id,
            EntitySource source,
            @NotBlank String content,
            @NotNull SenderRole senderRole
    ) {}
}
