package com.nuitinfo.explorer.service;

import com.nuitinfo.explorer.domain.entity.ExpeditionEntity;
import com.nuitinfo.explorer.domain.entity.VigilanceScoreEntity;
import com.nuitinfo.explorer.domain.enums.EntitySource;
import com.nuitinfo.explorer.dto.TelemetryDtos.CreateVigilanceScoreRequest;
import com.nuitinfo.explorer.dto.TelemetryDtos.VigilanceScoreDto;
import com.nuitinfo.explorer.realtime.RealtimePublisher;
import com.nuitinfo.explorer.repository.VigilanceScoreRepository;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class VigilanceService {

    private final VigilanceScoreRepository vigilanceRepository;
    private final ExpeditionService expeditionService;
    private final RealtimePublisher realtimePublisher;

    public VigilanceService(VigilanceScoreRepository vigilanceRepository,
                            ExpeditionService expeditionService,
                            RealtimePublisher realtimePublisher) {
        this.vigilanceRepository = vigilanceRepository;
        this.expeditionService = expeditionService;
        this.realtimePublisher = realtimePublisher;
    }

    @Transactional(readOnly = true)
    public List<VigilanceScoreDto> listScores(Integer limit) {
        ExpeditionEntity exp = expeditionService.requireCurrentExpedition();
        int size = (limit != null && limit > 0) ? Math.min(limit, 500) : 50;
        return vigilanceRepository.findByExpeditionIdOrderByTimestampDesc(exp.getId(), PageRequest.of(0, size))
                .stream()
                .map(this::toDto)
                .toList();
    }

    @Transactional
    public VigilanceScoreDto pushScore(CreateVigilanceScoreRequest request) {
        ExpeditionEntity exp = expeditionService.requireCurrentExpedition();
        if (request.id() != null) {
            Optional<VigilanceScoreEntity> existing = vigilanceRepository.findById(request.id());
            if (existing.isPresent()) {
                return toDto(existing.get());
            }
        }

        VigilanceScoreEntity entity = new VigilanceScoreEntity();
        entity.setId(request.id());
        entity.setExpeditionId(exp.getId());
        entity.setSource(request.source() != null ? request.source() : EntitySource.MOBILE);
        entity.setScore(request.score());
        entity.setComponents(request.components());
        entity.setTimestamp(request.timestamp() != null ? request.timestamp() : Instant.now());
        entity.setImmobilityDetected(request.immobilityDetected());
        entity.setImmobilityMinutes(request.immobilityMinutes());
        entity.setSourceLabel(request.sourceLabel());
        entity.setOriginSource(request.originSource() != null ? request.originSource() : EntitySource.MOBILE);

        VigilanceScoreDto dto = toDto(vigilanceRepository.save(entity));
        realtimePublisher.publishVigilance(exp.getId(), dto);
        return dto;
    }

    public VigilanceScoreDto toDto(VigilanceScoreEntity entity) {
        return new VigilanceScoreDto(
                entity.getId(),
                entity.getCreatedAt(),
                entity.getUpdatedAt(),
                entity.getSource(),
                entity.getSyncState(),
                entity.getScore(),
                entity.getComponents(),
                entity.getTimestamp(),
                entity.isImmobilityDetected(),
                entity.getImmobilityMinutes(),
                entity.getSourceLabel(),
                entity.getOriginSource()
        );
    }
}
