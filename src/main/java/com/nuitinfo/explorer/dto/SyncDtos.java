package com.nuitinfo.explorer.dto;

import com.fasterxml.jackson.databind.JsonNode;
import com.nuitinfo.explorer.domain.enums.SyncQueueAction;
import com.nuitinfo.explorer.domain.enums.SyncQueueEntityType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;
import java.util.List;

public final class SyncDtos {

    private SyncDtos() {}

    public record SyncQueueItemDto(
            @NotBlank String id,
            @NotNull SyncQueueEntityType entityType,
            @NotBlank String entityId,
            @NotNull SyncQueueAction action,
            @NotNull JsonNode payload,
            @NotNull Instant createdAt,
            String status
    ) {}

    public record SyncRequest(
            @NotEmpty @Valid List<SyncQueueItemDto> items
    ) {}

    public record SyncItemResult(
            String queueItemId,
            String entityId,
            String status,
            String reason
    ) {}

    public record SyncResponse(
            List<String> syncedIds,
            List<SyncItemResult> results
    ) {}
}
