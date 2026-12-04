package com.nuitinfo.explorer.service;

import com.nuitinfo.explorer.domain.entity.ExpeditionEntity;
import com.nuitinfo.explorer.domain.entity.OutingEntity;
import com.nuitinfo.explorer.domain.entity.OutingItem;
import com.nuitinfo.explorer.domain.enums.EntitySource;
import com.nuitinfo.explorer.domain.enums.OutingDifficulty;
import com.nuitinfo.explorer.domain.enums.OutingStatus;
import com.nuitinfo.explorer.domain.enums.ResourceCategory;
import com.nuitinfo.explorer.dto.OperationsDtos.CreateOutingRequest;
import com.nuitinfo.explorer.dto.OperationsDtos.OutingDto;
import com.nuitinfo.explorer.exception.BusinessConflictException;
import com.nuitinfo.explorer.exception.ResourceNotFoundException;
import com.nuitinfo.explorer.exception.UnprocessableBusinessException;
import com.nuitinfo.explorer.repository.OutingRepository;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OutingService {

    private final OutingRepository outingRepository;
    private final ExpeditionService expeditionService;

    public OutingService(OutingRepository outingRepository, ExpeditionService expeditionService) {
        this.outingRepository = outingRepository;
        this.expeditionService = expeditionService;
    }

    @Transactional(readOnly = true)
    public List<OutingDto> listOutings() {
        ExpeditionEntity exp = expeditionService.requireCurrentExpedition();
        return outingRepository.findByExpeditionIdOrderByCreatedAtDesc(exp.getId()).stream()
                .map(this::toDto)
                .toList();
    }

    @Transactional
    public OutingDto saveOuting(CreateOutingRequest request) {
        ExpeditionEntity exp = expeditionService.requireCurrentExpedition();
        if (request.id() != null) {
            Optional<OutingEntity> existing = outingRepository.findById(request.id());
            if (existing.isPresent()) {
                return toDto(existing.get());
            }
        }

        if (request.durationHours() < 1 || request.durationHours() > 12) {
            throw new UnprocessableBusinessException("La durée d'une sortie doit être comprise entre 1 et 12 heures");
        }

        OutingEntity entity = new OutingEntity();
        entity.setId(request.id());
        entity.setExpeditionId(exp.getId());
        entity.setSource(request.source() != null ? request.source() : EntitySource.WEB);
        entity.setTitle(request.title());
        entity.setDurationHours(request.durationHours());
        entity.setDifficulty(request.difficulty());
        entity.setMode(request.mode());
        entity.setExpectedTempC(request.expectedTempC());
        entity.setStatus(OutingStatus.PLANNED);
        entity.setEquipmentReady(request.equipmentReady() != null ? request.equipmentReady() : true);

        List<OutingItem> packItems = (request.packItems() != null && !request.packItems().isEmpty())
                ? request.packItems()
                : buildDefaultPackItems(request.durationHours(), request.difficulty(), request.expectedTempC());
        entity.setPackItems(packItems);

        List<String> blocking = new ArrayList<>();
        if (request.blockingIssues() != null) {
            blocking.addAll(request.blockingIssues());
        }
        if (request.expectedTempC() >= 45.0 && !blocking.contains("Température prévue >= 45 °C")) {
            blocking.add("Température prévue >= 45 °C");
        }
        entity.setBlockingIssues(blocking);

        return toDto(outingRepository.save(entity));
    }

    @Transactional
    public OutingDto startOuting(UUID id) {
        OutingEntity outing = outingRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Sortie introuvable : " + id));
        if (outing.getStatus() != OutingStatus.PLANNED) {
            throw new BusinessConflictException("Seule une sortie PLANNED peut être démarrée");
        }
        if (outing.getExpectedTempC() >= 45.0 || !outing.isEquipmentReady()
                || (outing.getBlockingIssues() != null && !outing.getBlockingIssues().isEmpty())) {
            throw new BusinessConflictException("Impossible de démarrer la sortie : conditions bloquantes actives");
        }

        outing.setStatus(OutingStatus.IN_PROGRESS);
        outing.setStartedAt(Instant.now());
        return toDto(outingRepository.save(outing));
    }

    public static double computeWaterLiters(int durationHours, OutingDifficulty difficulty, double expectedTempC) {
        double coeff = switch (difficulty) {
            case EASY -> 1.0;
            case MODERATE -> 1.25;
            case EXTREME -> 1.5;
        };
        double hotBonus = expectedTempC > 40.0 ? 0.25 : 0.0;
        double raw = durationHours * (0.5 + hotBonus) * coeff;
        return Math.round(raw * 100.0) / 100.0;
    }

    public static int computeFoodRations(int durationHours) {
        return Math.max(1, (int) Math.ceil(durationHours / 2.0));
    }

    private List<OutingItem> buildDefaultPackItems(int durationHours, OutingDifficulty difficulty, double expectedTempC) {
        OutingItem water = new OutingItem();
        water.setId("pack-water");
        water.setLabel("Réserve d'eau potable");
        water.setCategory(ResourceCategory.WATER);
        water.setRecommendedQuantity(computeWaterLiters(durationHours, difficulty, expectedTempC));
        water.setUnit("L");
        water.setChecked(false);
        water.setIndicativeNote("Calculé selon durée, difficulté et température prévue");

        OutingItem food = new OutingItem();
        food.setId("pack-food");
        food.setLabel("Rations alimentaires");
        food.setCategory(ResourceCategory.FOOD);
        food.setRecommendedQuantity((double) computeFoodRations(durationHours));
        food.setUnit("portions");
        food.setChecked(false);
        food.setIndicativeNote("1 portion toutes les 2 heures");

        OutingItem battery = new OutingItem();
        battery.setId("pack-battery");
        battery.setLabel("Batterie radio / balise GPS");
        battery.setCategory(ResourceCategory.BATTERY);
        battery.setRecommendedQuantity(Math.round(durationHours * 1.5 * 10.0) / 10.0);
        battery.setUnit("h autonomie");
        battery.setChecked(false);
        battery.setIndicativeNote("Marge de sécurité x1.5 requise");

        return List.of(water, food, battery);
    }

    public OutingDto toDto(OutingEntity entity) {
        return new OutingDto(
                entity.getId(),
                entity.getCreatedAt(),
                entity.getUpdatedAt(),
                entity.getSource(),
                entity.getSyncState(),
                entity.getTitle(),
                entity.getDurationHours(),
                entity.getDifficulty(),
                entity.getMode(),
                entity.getExpectedTempC(),
                entity.getStatus(),
                entity.getPackItems(),
                entity.isEquipmentReady(),
                entity.getBlockingIssues(),
                entity.getStartedAt()
        );
    }
}
