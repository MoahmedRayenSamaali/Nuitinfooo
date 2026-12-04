package com.nuitinfo.explorer.service;

import com.nuitinfo.explorer.domain.entity.ExpeditionEntity;
import com.nuitinfo.explorer.domain.entity.GeoPositionEntity;
import com.nuitinfo.explorer.domain.enums.EntitySource;
import com.nuitinfo.explorer.dto.TelemetryDtos.GeoPositionDto;
import com.nuitinfo.explorer.dto.TelemetryDtos.PushGeoPositionRequest;
import com.nuitinfo.explorer.realtime.RealtimePublisher;
import com.nuitinfo.explorer.repository.GeoPositionRepository;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class LocationService {

    private final GeoPositionRepository geoPositionRepository;
    private final ExpeditionService expeditionService;
    private final RealtimePublisher realtimePublisher;

    public LocationService(GeoPositionRepository geoPositionRepository,
                           ExpeditionService expeditionService,
                           RealtimePublisher realtimePublisher) {
        this.geoPositionRepository = geoPositionRepository;
        this.expeditionService = expeditionService;
        this.realtimePublisher = realtimePublisher;
    }

    @Transactional(readOnly = true)
    public List<GeoPositionDto> getLatestPositions() {
        ExpeditionEntity exp = expeditionService.requireCurrentExpedition();
        List<GeoPositionEntity> all = geoPositionRepository.findByExpeditionIdOrderByRecordedAtDesc(exp.getId());
        Map<String, GeoPositionDto> latestByEntity = new LinkedHashMap<>();
        for (GeoPositionEntity pos : all) {
            latestByEntity.putIfAbsent(pos.getEntityId(), toDto(pos));
        }
        return List.copyOf(latestByEntity.values());
    }

    @Transactional(readOnly = true)
    public List<GeoPositionDto> getHistory(Instant since, String entityId) {
        ExpeditionEntity exp = expeditionService.requireCurrentExpedition();
        List<GeoPositionEntity> rows;
        if (entityId != null && !entityId.isBlank() && since != null) {
            rows = geoPositionRepository.findByExpeditionIdAndEntityIdAndRecordedAtAfterOrderByRecordedAtDesc(
                    exp.getId(), entityId, since);
        } else if (entityId != null && !entityId.isBlank()) {
            rows = geoPositionRepository.findByExpeditionIdAndEntityIdOrderByRecordedAtDesc(exp.getId(), entityId);
        } else if (since != null) {
            rows = geoPositionRepository.findByExpeditionIdAndRecordedAtAfterOrderByRecordedAtDesc(exp.getId(), since);
        } else {
            rows = geoPositionRepository.findByExpeditionIdOrderByRecordedAtDesc(exp.getId());
        }
        return rows.stream().limit(200).map(this::toDto).toList();
    }

    @Transactional
    public GeoPositionDto pushPosition(PushGeoPositionRequest request) {
        ExpeditionEntity exp = expeditionService.requireCurrentExpedition();
        if (request.id() != null) {
            Optional<GeoPositionEntity> existing = geoPositionRepository.findById(request.id());
            if (existing.isPresent()) {
                return toDto(existing.get());
            }
        }

        GeoPositionEntity entity = new GeoPositionEntity();
        entity.setId(request.id());
        entity.setExpeditionId(exp.getId());
        entity.setSource(request.source() != null ? request.source() : EntitySource.MOBILE);
        entity.setEntityId(request.entityId());
        entity.setEntityType(request.entityType());
        entity.setLabel(request.label());
        entity.setLatitude(request.latitude());
        entity.setLongitude(request.longitude());
        entity.setAltitudeM(request.altitudeM());
        entity.setAccuracyM(request.accuracyM());
        entity.setSpeedKmh(request.speedKmh());
        entity.setHeadingDeg(request.headingDeg());
        entity.setRecordedAt(request.recordedAt() != null ? request.recordedAt() : Instant.now());

        GeoPositionDto dto = toDto(geoPositionRepository.save(entity));
        realtimePublisher.publishLocation(exp.getId(), dto);
        return dto;
    }

    public GeoPositionDto toDto(GeoPositionEntity entity) {
        return new GeoPositionDto(
                entity.getId(),
                entity.getCreatedAt(),
                entity.getUpdatedAt(),
                entity.getSource(),
                entity.getSyncState(),
                entity.getEntityId(),
                entity.getEntityType(),
                entity.getLabel(),
                entity.getLatitude(),
                entity.getLongitude(),
                entity.getAltitudeM(),
                entity.getAccuracyM(),
                entity.getSpeedKmh(),
                entity.getHeadingDeg(),
                entity.getRecordedAt()
        );
    }
}
