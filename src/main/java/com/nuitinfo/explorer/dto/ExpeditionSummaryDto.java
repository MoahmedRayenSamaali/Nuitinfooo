package com.nuitinfo.explorer.dto;

import com.nuitinfo.explorer.domain.enums.ConnectivityState;
import com.nuitinfo.explorer.domain.enums.StatusLevel;
import java.time.Instant;
import java.util.UUID;

public record ExpeditionSummaryDto(
        UUID id,
        String name,
        String sector,
        Integer dayNumber,
        StatusLevel globalStatus,
        Double ambientTempC,
        ConnectivityState connectivity,
        Instant lastSyncAt,
        boolean simulated
) {}
