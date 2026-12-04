package com.nuitinfo.explorer.service;

import com.nuitinfo.explorer.domain.entity.AssistanceMessageEntity;
import com.nuitinfo.explorer.domain.entity.ExpeditionEntity;
import com.nuitinfo.explorer.domain.enums.EntitySource;
import com.nuitinfo.explorer.domain.enums.MessageDeliveryState;
import com.nuitinfo.explorer.dto.OperationsDtos.AssistanceMessageDto;
import com.nuitinfo.explorer.dto.OperationsDtos.SendMessageRequest;
import com.nuitinfo.explorer.realtime.RealtimePublisher;
import com.nuitinfo.explorer.repository.AssistanceMessageRepository;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AssistanceService {

    private final AssistanceMessageRepository messageRepository;
    private final ExpeditionService expeditionService;
    private final RealtimePublisher realtimePublisher;

    public AssistanceService(AssistanceMessageRepository messageRepository,
                             ExpeditionService expeditionService,
                             RealtimePublisher realtimePublisher) {
        this.messageRepository = messageRepository;
        this.expeditionService = expeditionService;
        this.realtimePublisher = realtimePublisher;
    }

    @Transactional(readOnly = true)
    public List<AssistanceMessageDto> listMessages() {
        ExpeditionEntity exp = expeditionService.requireCurrentExpedition();
        return messageRepository.findByExpeditionIdOrderBySentAtAsc(exp.getId()).stream()
                .map(this::toDto)
                .toList();
    }

    @Transactional
    public AssistanceMessageDto sendMessage(SendMessageRequest request, String senderName) {
        ExpeditionEntity exp = expeditionService.requireCurrentExpedition();
        if (request.id() != null) {
            Optional<AssistanceMessageEntity> existing = messageRepository.findById(request.id());
            if (existing.isPresent()) {
                return toDto(existing.get());
            }
        }

        AssistanceMessageEntity entity = new AssistanceMessageEntity();
        entity.setId(request.id());
        entity.setExpeditionId(exp.getId());
        entity.setSource(request.source() != null ? request.source() : EntitySource.WEB);
        entity.setSenderRole(request.senderRole());
        entity.setSenderName(senderName != null ? senderName : request.senderRole().name());
        entity.setContent(request.content());
        entity.setDeliveryState(MessageDeliveryState.DELIVERED);
        entity.setSentAt(Instant.now());

        AssistanceMessageDto dto = toDto(messageRepository.save(entity));
        realtimePublisher.publishMessage(exp.getId(), dto);
        return dto;
    }

    public AssistanceMessageDto toDto(AssistanceMessageEntity entity) {
        return new AssistanceMessageDto(
                entity.getId(),
                entity.getCreatedAt(),
                entity.getUpdatedAt(),
                entity.getSource(),
                entity.getSyncState(),
                entity.getSenderRole(),
                entity.getSenderName(),
                entity.getContent(),
                entity.getDeliveryState(),
                entity.getSentAt()
        );
    }
}
