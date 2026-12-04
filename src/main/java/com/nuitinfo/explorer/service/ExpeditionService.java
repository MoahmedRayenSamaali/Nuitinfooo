package com.nuitinfo.explorer.service;

import com.nuitinfo.explorer.domain.entity.AlertEntity;
import com.nuitinfo.explorer.domain.entity.ExpeditionEntity;
import com.nuitinfo.explorer.domain.enums.AlertSeverity;
import com.nuitinfo.explorer.domain.enums.AlertWorkflowStatus;
import com.nuitinfo.explorer.domain.enums.ConnectivityState;
import com.nuitinfo.explorer.domain.enums.StatusLevel;
import com.nuitinfo.explorer.dto.ExpeditionSummaryDto;
import com.nuitinfo.explorer.exception.ResourceNotFoundException;
import com.nuitinfo.explorer.repository.AlertRepository;
import com.nuitinfo.explorer.repository.ExpeditionRepository;
import java.time.Instant;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ExpeditionService {

    private final ExpeditionRepository expeditionRepository;
    private final AlertRepository alertRepository;

    public ExpeditionService(ExpeditionRepository expeditionRepository, AlertRepository alertRepository) {
        this.expeditionRepository = expeditionRepository;
        this.alertRepository = alertRepository;
    }

    public ExpeditionEntity requireCurrentExpedition() {
        return expeditionRepository.findFirstByOrderByStartedAtDesc()
                .orElseThrow(() -> new ResourceNotFoundException("Aucune expédition active trouvée"));
    }

    @Transactional(readOnly = true)
    public ExpeditionSummaryDto getCurrentSummary() {
        ExpeditionEntity exp = requireCurrentExpedition();
        List<AlertEntity> activeAlerts = alertRepository.findByExpeditionIdAndStatus(
                exp.getId(), AlertWorkflowStatus.ACTIVE);
        StatusLevel globalStatus = computeGlobalStatus(activeAlerts);

        return new ExpeditionSummaryDto(
                exp.getId(),
                exp.getName(),
                exp.getSector(),
                exp.getDayNumber(),
                globalStatus,
                exp.getAmbientTempC(),
                ConnectivityState.ONLINE,
                exp.getLastSyncAt(),
                exp.isSimulated()
        );
    }

    @Transactional
    public void touchLastSync() {
        ExpeditionEntity exp = requireCurrentExpedition();
        exp.setLastSyncAt(Instant.now());
        expeditionRepository.save(exp);
    }

    public StatusLevel computeGlobalStatus(List<AlertEntity> activeAlerts) {
        if (activeAlerts.stream().anyMatch(a -> a.getSeverity() == AlertSeverity.CRITICAL)) {
            return StatusLevel.CRITICAL;
        }
        if (activeAlerts.stream().anyMatch(a -> a.getSeverity() == AlertSeverity.WARNING)) {
            return StatusLevel.WARNING;
        }
        if (activeAlerts.stream().anyMatch(a -> a.getSeverity() == AlertSeverity.INFO)) {
            return StatusLevel.INFO;
        }
        return StatusLevel.OK;
    }
}
