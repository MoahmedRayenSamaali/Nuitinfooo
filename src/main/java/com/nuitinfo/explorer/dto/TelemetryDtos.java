package com.nuitinfo.explorer.dto;

import com.nuitinfo.explorer.domain.entity.VigilanceComponents;
import com.nuitinfo.explorer.domain.enums.ActivityLevel;
import com.nuitinfo.explorer.domain.enums.EntitySource;
import com.nuitinfo.explorer.domain.enums.GeoEntityType;
import com.nuitinfo.explorer.domain.enums.StatusLevel;
import com.nuitinfo.explorer.domain.enums.SyncState;
import com.nuitinfo.explorer.domain.enums.WeatherDataOrigin;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class TelemetryDtos {

    private TelemetryDtos() {}

    public record GeoPositionDto(
            UUID id,
            Instant createdAt,
            Instant updatedAt,
            EntitySource source,
            SyncState syncState,
            String entityId,
            GeoEntityType entityType,
            String label,
            Double latitude,
            Double longitude,
            Double altitudeM,
            Double accuracyM,
            Double speedKmh,
            Double headingDeg,
            Instant recordedAt
    ) {}

    public record PushGeoPositionRequest(
            UUID id,
            EntitySource source,
            @NotBlank String entityId,
            @NotNull GeoEntityType entityType,
            @NotBlank String label,
            @NotNull @DecimalMin("-90.0") @DecimalMax("90.0") Double latitude,
            @NotNull @DecimalMin("-180.0") @DecimalMax("180.0") Double longitude,
            Double altitudeM,
            @DecimalMin("0.0") Double accuracyM,
            @DecimalMin("0.0") Double speedKmh,
            @DecimalMin("0.0") @DecimalMax("360.0") Double headingDeg,
            Instant recordedAt
    ) {}

    public record HealthMeasurementDto(
            UUID id,
            Instant createdAt,
            Instant updatedAt,
            EntitySource source,
            SyncState syncState,
            Integer heartRateBpm,
            Double bodyTempC,
            ActivityLevel activityLevel,
            Integer hydrationEstimatePct,
            Integer fatigueLevel,
            List<String> symptoms,
            String notes,
            Instant recordedAt
    ) {}

    public record CreateHealthMeasurementRequest(
            UUID id,
            EntitySource source,
            @NotNull @Positive Integer heartRateBpm,
            @DecimalMin("30.0") @DecimalMax("45.0") Double bodyTempC,
            @NotNull ActivityLevel activityLevel,
            @Min(0) @Max(100) Integer hydrationEstimatePct,
            @Min(1) @Max(5) Integer fatigueLevel,
            List<String> symptoms,
            String notes,
            Instant recordedAt
    ) {}

    public record VigilanceScoreDto(
            UUID id,
            Instant createdAt,
            Instant updatedAt,
            EntitySource source,
            SyncState syncState,
            Integer score,
            VigilanceComponents components,
            Instant timestamp,
            boolean immobilityDetected,
            Integer immobilityMinutes,
            String sourceLabel,
            EntitySource originSource
    ) {}

    public record CreateVigilanceScoreRequest(
            UUID id,
            EntitySource source,
            @NotNull @Min(0) @Max(100) Integer score,
            @NotNull VigilanceComponents components,
            Instant timestamp,
            boolean immobilityDetected,
            Integer immobilityMinutes,
            @NotBlank String sourceLabel,
            EntitySource originSource
    ) {}

    public record WeatherForecastPointDto(
            String time,
            Double tempC,
            Double windKmh,
            Double gustKmh,
            Double humidityPct,
            Double uvIndex,
            Integer weatherCode,
            Double precipitationProbPct
    ) {}

    public record WeatherSnapshotDto(
            Double latitude,
            Double longitude,
            WeatherDataOrigin origin,
            Instant fetchedAt,
            Double currentTempC,
            Double humidityPct,
            Double windKmh,
            Double gustKmh,
            Double uvIndex,
            boolean stormRiskIn3h,
            Double heatRiskIndex,
            StatusLevel heatRiskLevel,
            List<WeatherForecastPointDto> hourlyForecast24h,
            List<WeatherForecastPointDto> dailyForecast7d
    ) {}
}
