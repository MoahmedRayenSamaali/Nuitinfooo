package com.nuitinfo.explorer.service;

import com.nuitinfo.explorer.domain.entity.EmergencyEventEntity;
import com.nuitinfo.explorer.domain.entity.ExpeditionEntity;
import com.nuitinfo.explorer.domain.enums.AlertSeverity;
import com.nuitinfo.explorer.domain.enums.AlertType;
import com.nuitinfo.explorer.domain.enums.EntitySource;
import com.nuitinfo.explorer.domain.enums.SosState;
import com.nuitinfo.explorer.dto.AlertDtos.CreateAlertRequest;
import com.nuitinfo.explorer.dto.OperationsDtos.ActivateSosRequest;
import com.nuitinfo.explorer.dto.OperationsDtos.EmergencyEventDto;
import com.nuitinfo.explorer.exception.BusinessConflictException;
import com.nuitinfo.explorer.exception.ResourceNotFoundException;
import com.nuitinfo.explorer.realtime.RealtimePublisher;
import com.nuitinfo.explorer.repository.EmergencyEventRepository;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class EmergencyService {

    private final EmergencyEventRepository emergencyRepository;
    private final ExpeditionService expeditionService;
    private final AlertService alertService;
    private final RealtimePublisher realtimePublisher;
    private final AuditLogService auditLogService;

    public EmergencyService(EmergencyEventRepository emergencyRepository,
                            ExpeditionService expeditionService,
                            AlertService alertService,
                            RealtimePublisher realtimePublisher,
                            AuditLogService auditLogService) {
        this.emergencyRepository = emergencyRepository;
        this.expeditionService = expeditionService;
        this.alertService = alertService;
        this.realtimePublisher = realtimePublisher;
        this.auditLogService = auditLogService;
    }

    @Transactional(readOnly = true)
    public List<EmergencyEventDto> listSos() {
        ExpeditionEntity exp = expeditionService.requireCurrentExpedition();
        return emergencyRepository.findByExpeditionIdOrderByActivatedAtDesc(exp.getId()).stream()
                .map(this::toDto)
                .toList();
    }

    @Transactional
    public EmergencyEventDto activateSos(ActivateSosRequest request) {
        ExpeditionEntity exp = expeditionService.requireCurrentExpedition();
        if (request.id() != null) {
            Optional<EmergencyEventEntity> existing = emergencyRepository.findById(request.id());
            if (existing.isPresent()) {
                return toDto(existing.get());
            }
        }

        Instant now = Instant.now();
        EmergencyEventEntity entity = new EmergencyEventEntity();
        entity.setId(request.id());
        entity.setExpeditionId(exp.getId());
        entity.setSource(request.source() != null ? request.source() : EntitySource.WEB);
        entity.setSosState(SosState.TRANSMITTED);
        entity.setLatitude(request.latitude());
        entity.setLongitude(request.longitude());
        entity.setReason(request.reason());
        entity.setActivatedAt(request.activatedAt() != null ? request.activatedAt() : now);
        entity.setTransmittedAt(now);

        EmergencyEventEntity saved = emergencyRepository.save(entity);
        EmergencyEventDto dto = toDto(saved);

        auditLogService.log("SOS_ACTIVATED", "EmergencyEvent", saved.getId().toString(), request.reason());
        realtimePublisher.publishSos(exp.getId(), dto);

        alertService.triggerAlert(new CreateAlertRequest(
                null,
                entity.getSource(),
                "emergency_sos",
                AlertType.EMERGENCY_SOS,
                AlertSeverity.CRITICAL,
                null,
                "SOS d'urgence déclenché",
                "Signal SOS transmis : " + request.reason(),
                "Contacter l'explorateur immédiatement et préparer l'évacuation.",
                "Balise SOS Explorateur"
        ));

        return dto;
    }

    @Transactional
    public EmergencyEventDto acknowledgeSos(UUID id, String acknowledgedBy) {
        EmergencyEventEntity entity = emergencyRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Événement SOS introuvable : " + id));

        if (entity.getSosState() == SosState.ACKNOWLEDGED) {
            throw new BusinessConflictException("Ce SOS est déjà acquitté");
        }
        if (entity.getSosState() != SosState.TRANSMITTED) {
            throw new BusinessConflictException("Le SOS doit être à l'état TRANSMITTED avant acquittement");
        }

        entity.setSosState(SosState.ACKNOWLEDGED);
        entity.setAcknowledgedAt(Instant.now());
        entity.setAcknowledgedBy(acknowledgedBy != null && !acknowledgedBy.isBlank() ? acknowledgedBy : "QG Star Command");

        EmergencyEventDto dto = toDto(emergencyRepository.save(entity));
        auditLogService.log("SOS_ACKNOWLEDGED", "EmergencyEvent", id.toString(), "by=" + entity.getAcknowledgedBy());
        realtimePublisher.publishSos(entity.getExpeditionId(), dto);
        return dto;
    }

    public EmergencyEventDto toDto(EmergencyEventEntity entity) {
        return new EmergencyEventDto(
                entity.getId(),
                entity.getCreatedAt(),
                entity.getUpdatedAt(),
                entity.getSource(),
                entity.getSyncState(),
                entity.getSosState(),
                entity.getLatitude(),
                entity.getLongitude(),
                entity.getReason(),
                entity.getActivatedAt(),
                entity.getTransmittedAt(),
                entity.getAcknowledgedAt(),
                entity.getAcknowledgedBy()
        );
    }
}
