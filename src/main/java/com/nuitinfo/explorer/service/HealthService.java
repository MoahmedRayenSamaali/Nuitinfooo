package com.nuitinfo.explorer.service;

import com.nuitinfo.explorer.domain.entity.ExpeditionEntity;
import com.nuitinfo.explorer.domain.entity.HealthMeasurementEntity;
import com.nuitinfo.explorer.domain.enums.EntitySource;
import com.nuitinfo.explorer.dto.TelemetryDtos.CreateHealthMeasurementRequest;
import com.nuitinfo.explorer.dto.TelemetryDtos.HealthMeasurementDto;
import com.nuitinfo.explorer.repository.HealthMeasurementRepository;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class HealthService {

    private final HealthMeasurementRepository healthRepository;
    private final ExpeditionService expeditionService;
    private final AuditLogService auditLogService;

    public HealthService(HealthMeasurementRepository healthRepository,
                         ExpeditionService expeditionService,
                         AuditLogService auditLogService) {
        this.healthRepository = healthRepository;
        this.expeditionService = expeditionService;
        this.auditLogService = auditLogService;
    }

    @Transactional(readOnly = true)
    public List<HealthMeasurementDto> listMeasurements() {
        ExpeditionEntity exp = expeditionService.requireCurrentExpedition();
        return healthRepository.findByExpeditionIdOrderByRecordedAtDesc(exp.getId()).stream()
                .map(this::toDto)
                .toList();
    }

    @Transactional
    public HealthMeasurementDto addMeasurement(CreateHealthMeasurementRequest request) {
        ExpeditionEntity exp = expeditionService.requireCurrentExpedition();
        if (request.id() != null) {
            Optional<HealthMeasurementEntity> existing = healthRepository.findById(request.id());
            if (existing.isPresent()) {
                return toDto(existing.get());
            }
        }

        HealthMeasurementEntity entity = new HealthMeasurementEntity();
        entity.setId(request.id());
        entity.setExpeditionId(exp.getId());
        entity.setSource(request.source() != null ? request.source() : EntitySource.WEB);
        entity.setHeartRateBpm(request.heartRateBpm());
        entity.setBodyTempC(request.bodyTempC());
        entity.setActivityLevel(request.activityLevel());
        entity.setHydrationEstimatePct(request.hydrationEstimatePct());
        entity.setFatigueLevel(request.fatigueLevel());
        entity.setSymptoms(request.symptoms());
        entity.setNotes(request.notes());
        entity.setRecordedAt(request.recordedAt() != null ? request.recordedAt() : Instant.now());

        HealthMeasurementEntity saved = healthRepository.save(entity);
        auditLogService.log("HEALTH_REPORT_CREATED", "HealthMeasurement", saved.getId().toString(),
                "hr=" + saved.getHeartRateBpm());
        return toDto(saved);
    }

    public HealthMeasurementDto toDto(HealthMeasurementEntity entity) {
        return new HealthMeasurementDto(
                entity.getId(),
                entity.getCreatedAt(),
                entity.getUpdatedAt(),
                entity.getSource(),
                entity.getSyncState(),
                entity.getHeartRateBpm(),
                entity.getBodyTempC(),
                entity.getActivityLevel(),
                entity.getHydrationEstimatePct(),
                entity.getFatigueLevel(),
                entity.getSymptoms(),
                entity.getNotes(),
                entity.getRecordedAt()
        );
    }
}
