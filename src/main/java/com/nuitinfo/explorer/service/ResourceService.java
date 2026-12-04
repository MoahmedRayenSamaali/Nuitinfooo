package com.nuitinfo.explorer.service;

import com.nuitinfo.explorer.domain.entity.ExpeditionEntity;
import com.nuitinfo.explorer.domain.entity.ResourceItemEntity;
import com.nuitinfo.explorer.domain.enums.ResourceCategory;
import com.nuitinfo.explorer.dto.OperationsDtos.ResourceItemDto;
import com.nuitinfo.explorer.exception.BusinessConflictException;
import com.nuitinfo.explorer.exception.ResourceNotFoundException;
import com.nuitinfo.explorer.repository.ResourceItemRepository;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ResourceService {

    private final ResourceItemRepository resourceRepository;
    private final ExpeditionService expeditionService;

    public ResourceService(ResourceItemRepository resourceRepository, ExpeditionService expeditionService) {
        this.resourceRepository = resourceRepository;
        this.expeditionService = expeditionService;
    }

    @Transactional(readOnly = true)
    public List<ResourceItemDto> listResources() {
        ExpeditionEntity exp = expeditionService.requireCurrentExpedition();
        return resourceRepository.findByExpeditionIdOrderByCategoryAscNameAsc(exp.getId()).stream()
                .map(this::toDto)
                .toList();
    }

    @Transactional
    public ResourceItemDto consumeResource(UUID id, double delta) {
        ResourceItemEntity item = resourceRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Ressource introuvable : " + id));

        if (item.getQuantity() < delta) {
            throw new BusinessConflictException("Stock insuffisant pour " + item.getName()
                    + " (disponible=" + item.getQuantity() + ", demandé=" + delta + ")");
        }

        double nextQty = Math.round((item.getQuantity() - delta) * 100.0) / 100.0;
        item.setQuantity(Math.max(0.0, nextQty));
        return toDto(resourceRepository.save(item));
    }

    @Transactional(readOnly = true)
    public double computeWaterHoursLeft(UUID expeditionId) {
        return resourceRepository.findByExpeditionIdAndCategory(expeditionId, ResourceCategory.WATER)
                .stream()
                .mapToDouble(item -> {
                    Double hours = computeAutonomyHours(item);
                    return hours != null ? hours : 99.0;
                })
                .min()
                .orElse(99.0);
    }

    public static Double computeAutonomyHours(ResourceItemEntity item) {
        if (item.getCategory() != ResourceCategory.WATER || item.getDailyConsumption() <= 0) {
            return null;
        }
        double hours = item.getQuantity() / (item.getDailyConsumption() / 24.0);
        return Math.round(hours * 10.0) / 10.0;
    }

    public static Double computeAutonomyDays(ResourceItemEntity item) {
        if (item.getDailyConsumption() <= 0) {
            return null;
        }
        double days = item.getQuantity() / item.getDailyConsumption();
        return Math.round(days * 10.0) / 10.0;
    }

    public ResourceItemDto toDto(ResourceItemEntity entity) {
        return new ResourceItemDto(
                entity.getId(),
                entity.getCreatedAt(),
                entity.getUpdatedAt(),
                entity.getSource(),
                entity.getSyncState(),
                entity.getName(),
                entity.getCategory(),
                entity.getQuantity(),
                entity.getMaxQuantity(),
                entity.getMinThreshold(),
                entity.getUnit(),
                entity.getDailyConsumption(),
                entity.getAssumptionNote(),
                computeAutonomyHours(entity),
                computeAutonomyDays(entity)
        );
    }
}
