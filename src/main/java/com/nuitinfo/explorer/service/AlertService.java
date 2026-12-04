package com.nuitinfo.explorer.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.nuitinfo.explorer.domain.entity.AlertEntity;
import com.nuitinfo.explorer.domain.entity.ExpeditionEntity;
import com.nuitinfo.explorer.domain.enums.AlertSeverity;
import com.nuitinfo.explorer.domain.enums.AlertType;
import com.nuitinfo.explorer.domain.enums.AlertWorkflowStatus;
import com.nuitinfo.explorer.domain.enums.EntitySource;
import com.nuitinfo.explorer.dto.AlertDtos.AlertDto;
import com.nuitinfo.explorer.dto.AlertDtos.AlertRuleDto;
import com.nuitinfo.explorer.dto.AlertDtos.CreateAlertRequest;
import com.nuitinfo.explorer.exception.BusinessConflictException;
import com.nuitinfo.explorer.exception.ResourceNotFoundException;
import com.nuitinfo.explorer.realtime.RealtimePublisher;
import com.nuitinfo.explorer.repository.AlertRepository;
import jakarta.annotation.PostConstruct;
import java.io.IOException;
import java.io.InputStream;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AlertService {

    private final AlertRepository alertRepository;
    private final ExpeditionService expeditionService;
    private final RealtimePublisher realtimePublisher;
    private final AuditLogService auditLogService;
    private final ObjectMapper objectMapper;

    private List<AlertRuleDto> cachedRules = List.of();

    public AlertService(AlertRepository alertRepository,
                        ExpeditionService expeditionService,
                        RealtimePublisher realtimePublisher,
                        AuditLogService auditLogService,
                        ObjectMapper objectMapper) {
        this.alertRepository = alertRepository;
        this.expeditionService = expeditionService;
        this.realtimePublisher = realtimePublisher;
        this.auditLogService = auditLogService;
        this.objectMapper = objectMapper;
    }

    @PostConstruct
    void loadRules() {
        try (InputStream is = new ClassPathResource("alert-rules.json").getInputStream()) {
            this.cachedRules = objectMapper.readValue(is, new TypeReference<>() {});
        } catch (IOException ex) {
            throw new IllegalStateException("Impossible de charger alert-rules.json", ex);
        }
    }

    public List<AlertRuleDto> getRules() {
        return cachedRules;
    }

    @Transactional(readOnly = true)
    public List<AlertDto> listAlerts(AlertSeverity severity, AlertWorkflowStatus status, AlertType type) {
        ExpeditionEntity exp = expeditionService.requireCurrentExpedition();
        return alertRepository.findByExpeditionIdOrderByCreatedAtDesc(exp.getId()).stream()
                .filter(a -> severity == null || a.getSeverity() == severity)
                .filter(a -> status == null || a.getStatus() == status)
                .filter(a -> type == null || a.getType() == type)
                .sorted(Comparator
                        .comparingInt((AlertEntity a) -> severityRank(a.getSeverity())).reversed()
                        .thenComparing(AlertEntity::getCreatedAt, Comparator.reverseOrder()))
                .map(this::toDto)
                .toList();
    }

    @Transactional
    public AlertDto triggerAlert(CreateAlertRequest request) {
        ExpeditionEntity exp = expeditionService.requireCurrentExpedition();
        if (request.id() != null) {
            Optional<AlertEntity> existing = alertRepository.findById(request.id());
            if (existing.isPresent()) {
                return toDto(existing.get());
            }
        }

        AlertEntity entity = new AlertEntity();
        entity.setId(request.id());
        entity.setExpeditionId(exp.getId());
        entity.setSource(request.source() != null ? request.source() : EntitySource.WEB);
        entity.setRuleId(request.ruleId());
        entity.setType(request.type());
        entity.setSeverity(request.severity());
        entity.setStatus(request.status() != null ? request.status() : AlertWorkflowStatus.ACTIVE);
        entity.setTitle(request.title());
        entity.setMessage(request.message());
        entity.setRecommendedAction(request.recommendedAction());
        entity.setSourceLabel(request.sourceLabel());

        AlertDto dto = toDto(alertRepository.save(entity));
        realtimePublisher.publishAlert(exp.getId(), dto);
        return dto;
    }

    @Transactional
    public AlertDto acknowledgeAlert(UUID id) {
        AlertEntity alert = alertRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Alerte introuvable : " + id));
        if (alert.getStatus() == AlertWorkflowStatus.RESOLVED) {
            throw new BusinessConflictException("Impossible d'acquitter une alerte déjà résolue");
        }
        if (alert.getStatus() == AlertWorkflowStatus.ACTIVE) {
            alert.setStatus(AlertWorkflowStatus.ACKNOWLEDGED);
            alert.setAcknowledgedAt(Instant.now());
            alert = alertRepository.save(alert);
            if (alert.getSeverity() == AlertSeverity.CRITICAL) {
                auditLogService.log("ALERT_ACK_CRITICAL", "Alert", id.toString(), alert.getTitle());
            }
        }
        AlertDto dto = toDto(alert);
        realtimePublisher.publishAlert(alert.getExpeditionId(), dto);
        return dto;
    }

    @Transactional
    public AlertDto resolveAlert(UUID id) {
        AlertEntity alert = alertRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Alerte introuvable : " + id));
        if (alert.getStatus() != AlertWorkflowStatus.RESOLVED) {
            alert.setStatus(AlertWorkflowStatus.RESOLVED);
            alert.setResolvedAt(Instant.now());
            if (alert.getAcknowledgedAt() == null) {
                alert.setAcknowledgedAt(alert.getResolvedAt());
            }
            alert = alertRepository.save(alert);
            if (alert.getSeverity() == AlertSeverity.CRITICAL) {
                auditLogService.log("ALERT_RESOLVE_CRITICAL", "Alert", id.toString(), alert.getTitle());
            }
        }
        AlertDto dto = toDto(alert);
        realtimePublisher.publishAlert(alert.getExpeditionId(), dto);
        return dto;
    }

    private int severityRank(AlertSeverity severity) {
        return switch (severity) {
            case CRITICAL -> 3;
            case WARNING -> 2;
            case INFO -> 1;
        };
    }

    public AlertDto toDto(AlertEntity entity) {
        return new AlertDto(
                entity.getId(),
                entity.getCreatedAt(),
                entity.getUpdatedAt(),
                entity.getSource(),
                entity.getSyncState(),
                entity.getRuleId(),
                entity.getType(),
                entity.getSeverity(),
                entity.getStatus(),
                entity.getTitle(),
                entity.getMessage(),
                entity.getRecommendedAction(),
                entity.getSourceLabel(),
                entity.getAcknowledgedAt(),
                entity.getResolvedAt()
        );
    }
}
