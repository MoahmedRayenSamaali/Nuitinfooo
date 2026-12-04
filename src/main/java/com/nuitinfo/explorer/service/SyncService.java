package com.nuitinfo.explorer.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.nuitinfo.explorer.domain.entity.ProcessedSyncItemEntity;
import com.nuitinfo.explorer.dto.AlertDtos.CreateAlertRequest;
import com.nuitinfo.explorer.dto.OperationsDtos.ActivateSosRequest;
import com.nuitinfo.explorer.dto.OperationsDtos.CompleteTaskRequest;
import com.nuitinfo.explorer.dto.OperationsDtos.ConsumeResourceRequest;
import com.nuitinfo.explorer.dto.OperationsDtos.CreateOutingRequest;
import com.nuitinfo.explorer.dto.OperationsDtos.CreateTaskRequest;
import com.nuitinfo.explorer.dto.OperationsDtos.SendMessageRequest;
import com.nuitinfo.explorer.dto.SyncDtos.SyncItemResult;
import com.nuitinfo.explorer.dto.SyncDtos.SyncQueueItemDto;
import com.nuitinfo.explorer.dto.SyncDtos.SyncRequest;
import com.nuitinfo.explorer.dto.SyncDtos.SyncResponse;
import com.nuitinfo.explorer.dto.TelemetryDtos.CreateHealthMeasurementRequest;
import com.nuitinfo.explorer.domain.enums.SyncQueueAction;
import com.nuitinfo.explorer.exception.BusinessConflictException;
import com.nuitinfo.explorer.repository.ProcessedSyncItemRepository;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

@Service
public class SyncService {

    private final ProcessedSyncItemRepository processedSyncRepository;
    private final HealthService healthService;
    private final OutingService outingService;
    private final TaskService taskService;
    private final ResourceService resourceService;
    private final EmergencyService emergencyService;
    private final AssistanceService assistanceService;
    private final AlertService alertService;
    private final ExpeditionService expeditionService;
    private final ObjectMapper objectMapper;
    private final TransactionTemplate itemTxTemplate;

    public SyncService(ProcessedSyncItemRepository processedSyncRepository,
                       HealthService healthService,
                       OutingService outingService,
                       TaskService taskService,
                       ResourceService resourceService,
                       EmergencyService emergencyService,
                       AssistanceService assistanceService,
                       AlertService alertService,
                       ExpeditionService expeditionService,
                       ObjectMapper objectMapper,
                       PlatformTransactionManager transactionManager) {
        this.processedSyncRepository = processedSyncRepository;
        this.healthService = healthService;
        this.outingService = outingService;
        this.taskService = taskService;
        this.resourceService = resourceService;
        this.emergencyService = emergencyService;
        this.assistanceService = assistanceService;
        this.alertService = alertService;
        this.expeditionService = expeditionService;
        this.objectMapper = objectMapper;
        this.itemTxTemplate = new TransactionTemplate(transactionManager);
        this.itemTxTemplate.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
    }

    public SyncResponse processQueue(SyncRequest request, String actorName) {
        List<SyncQueueItemDto> ordered = request.items().stream()
                .sorted(Comparator.comparing(SyncQueueItemDto::createdAt))
                .toList();

        List<String> syncedIds = new ArrayList<>();
        List<SyncItemResult> results = new ArrayList<>();

        for (SyncQueueItemDto item : ordered) {
            if (processedSyncRepository.existsById(item.id())) {
                syncedIds.add(item.id());
                results.add(new SyncItemResult(item.id(), item.entityId(), "SYNCED", "Already processed"));
                continue;
            }

            try {
                itemTxTemplate.executeWithoutResult(status -> {
                    try {
                        dispatchItem(item, actorName);
                        processedSyncRepository.save(new ProcessedSyncItemEntity(
                                item.id(), item.entityType(), item.entityId(), item.action(), Instant.now()));
                    } catch (RuntimeException ex) {
                        throw ex;
                    } catch (Exception ex) {
                        throw new IllegalStateException(ex.getMessage(), ex);
                    }
                });
                syncedIds.add(item.id());
                results.add(new SyncItemResult(item.id(), item.entityId(), "SYNCED", null));
            } catch (BusinessConflictException ex) {
                results.add(new SyncItemResult(item.id(), item.entityId(), "CONFLICT", ex.getMessage()));
            } catch (Exception ex) {
                results.add(new SyncItemResult(item.id(), item.entityId(), "ERROR", ex.getMessage()));
            }
        }

        expeditionService.touchLastSync();
        return new SyncResponse(syncedIds, results);
    }

    private void dispatchItem(SyncQueueItemDto item, String actorName) throws Exception {
        switch (item.entityType()) {
            case HEALTH_REPORT -> {
                CreateHealthMeasurementRequest req = objectMapper.treeToValue(
                        item.payload(), CreateHealthMeasurementRequest.class);
                healthService.addMeasurement(req);
            }
            case OUTING -> {
                CreateOutingRequest req = objectMapper.treeToValue(item.payload(), CreateOutingRequest.class);
                outingService.saveOuting(req);
            }
            case TASK -> {
                if (item.action() == SyncQueueAction.CREATE) {
                    CreateTaskRequest req = objectMapper.treeToValue(item.payload(), CreateTaskRequest.class);
                    taskService.addTask(req);
                } else if (item.action() == SyncQueueAction.UPDATE) {
                    CompleteTaskRequest req = objectMapper.treeToValue(item.payload(), CompleteTaskRequest.class);
                    taskService.markCompleted(UUID.fromString(item.entityId()), req.proofNote());
                }
            }
            case RESOURCE -> {
                ConsumeResourceRequest req = objectMapper.treeToValue(item.payload(), ConsumeResourceRequest.class);
                resourceService.consumeResource(UUID.fromString(item.entityId()), req.delta());
            }
            case SOS -> {
                ActivateSosRequest req = objectMapper.treeToValue(item.payload(), ActivateSosRequest.class);
                emergencyService.activateSos(req);
            }
            case MESSAGE -> {
                SendMessageRequest req = objectMapper.treeToValue(item.payload(), SendMessageRequest.class);
                assistanceService.sendMessage(req, actorName);
            }
            case ALERT -> {
                CreateAlertRequest req = objectMapper.treeToValue(item.payload(), CreateAlertRequest.class);
                alertService.triggerAlert(req);
            }
        }
    }
}
