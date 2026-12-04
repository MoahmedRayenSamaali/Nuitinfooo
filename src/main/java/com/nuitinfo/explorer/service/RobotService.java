package com.nuitinfo.explorer.service;

import com.nuitinfo.explorer.domain.entity.ExpeditionEntity;
import com.nuitinfo.explorer.domain.entity.RobotStatusEntity;
import com.nuitinfo.explorer.domain.entity.RobotTelemetryEntity;
import com.nuitinfo.explorer.domain.enums.EntitySource;
import com.nuitinfo.explorer.domain.enums.Qrx16AssistanceState;
import com.nuitinfo.explorer.domain.enums.RobotOperationalStatus;
import com.nuitinfo.explorer.dto.OperationsDtos.PushRobotTelemetryRequest;
import com.nuitinfo.explorer.dto.OperationsDtos.RobotStatusDto;
import com.nuitinfo.explorer.dto.OperationsDtos.RobotTelemetryDto;
import com.nuitinfo.explorer.exception.ResourceNotFoundException;
import com.nuitinfo.explorer.realtime.RealtimePublisher;
import com.nuitinfo.explorer.repository.RobotStatusRepository;
import com.nuitinfo.explorer.repository.RobotTelemetryRepository;
import java.time.Instant;
import java.util.List;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class RobotService {

    private final RobotStatusRepository robotStatusRepository;
    private final RobotTelemetryRepository robotTelemetryRepository;
    private final ExpeditionService expeditionService;
    private final RealtimePublisher realtimePublisher;
    private final AuditLogService auditLogService;

    public RobotService(RobotStatusRepository robotStatusRepository,
                        RobotTelemetryRepository robotTelemetryRepository,
                        ExpeditionService expeditionService,
                        RealtimePublisher realtimePublisher,
                        AuditLogService auditLogService) {
        this.robotStatusRepository = robotStatusRepository;
        this.robotTelemetryRepository = robotTelemetryRepository;
        this.expeditionService = expeditionService;
        this.realtimePublisher = realtimePublisher;
        this.auditLogService = auditLogService;
    }

    @Transactional(readOnly = true)
    public List<RobotStatusDto> listRobots() {
        ExpeditionEntity exp = expeditionService.requireCurrentExpedition();
        return robotStatusRepository.findByExpeditionIdOrderByRobotNameAsc(exp.getId()).stream()
                .map(this::toStatusDto)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<RobotTelemetryDto> listTelemetry(String robotName, Integer limit) {
        ExpeditionEntity exp = expeditionService.requireCurrentExpedition();
        int size = (limit != null && limit > 0) ? Math.min(limit, 500) : 100;
        PageRequest page = PageRequest.of(0, size);

        List<RobotTelemetryEntity> rows = (robotName != null && !robotName.isBlank())
                ? robotTelemetryRepository.findByExpeditionIdAndRobotNameOrderByRecordedAtDesc(exp.getId(), robotName, page)
                : robotTelemetryRepository.findByExpeditionIdOrderByRecordedAtDesc(exp.getId(), page);

        return rows.stream().map(this::toTelemetryDto).toList();
    }

    @Transactional
    public RobotTelemetryDto pushTelemetry(String robotName, PushRobotTelemetryRequest request) {
        ExpeditionEntity exp = expeditionService.requireCurrentExpedition();
        RobotStatusEntity robot = robotStatusRepository.findByExpeditionIdAndRobotName(exp.getId(), robotName)
                .orElseThrow(() -> new ResourceNotFoundException("Robot introuvable : " + robotName));

        Instant recordedAt = request.recordedAt() != null ? request.recordedAt() : Instant.now();

        RobotTelemetryEntity telemetry = new RobotTelemetryEntity();
        telemetry.setId(request.id());
        telemetry.setExpeditionId(exp.getId());
        telemetry.setSource(request.source() != null ? request.source() : EntitySource.ROBOT);
        telemetry.setRobotName(robotName);
        telemetry.setBatteryPct(request.batteryPct());
        telemetry.setSpeedKmh(request.speedKmh());
        telemetry.setInternalTempC(request.internalTempC());
        telemetry.setSignalStrengthPct(request.signalStrengthPct());
        telemetry.setSector(request.sector());
        telemetry.setSnakeAlertDetected(request.snakeAlertDetected());
        telemetry.setRecordedAt(recordedAt);

        RobotTelemetryDto dto = toTelemetryDto(robotTelemetryRepository.save(telemetry));

        robot.setBatteryPct(request.batteryPct());
        robot.setLastCommunicationAt(recordedAt);
        robot.setOperationalStatus(request.batteryPct() < 20
                ? RobotOperationalStatus.WARNING
                : RobotOperationalStatus.NOMINAL);
        if (Boolean.TRUE.equals(request.snakeAlertDetected())) {
            robot.setOperationalStatus(RobotOperationalStatus.CRITICAL);
            robot.setSnakeDetectionNote("Présence potentielle de serpent détectée dans le secteur " + request.sector());
        }
        robotStatusRepository.save(robot);

        realtimePublisher.publishRobot(exp.getId(), dto);
        return dto;
    }

    @Transactional
    public RobotStatusDto requestQrx16Assistance() {
        ExpeditionEntity exp = expeditionService.requireCurrentExpedition();
        RobotStatusEntity qrx16 = robotStatusRepository.findByExpeditionIdAndRobotName(exp.getId(), "QrX16")
                .orElseThrow(() -> new ResourceNotFoundException("Robot QrX16 introuvable"));

        qrx16.setAssistanceState(Qrx16AssistanceState.ACCEPTED);
        qrx16.setLastCommunicationAt(Instant.now());
        RobotStatusDto dto = toStatusDto(robotStatusRepository.save(qrx16));
        auditLogService.log("QRX16_ASSIST_REQUESTED", "Robot", "QrX16", "Assistance demandée par l'explorateur");
        realtimePublisher.publishRobot(exp.getId(), dto);
        return dto;
    }

    public RobotStatusDto toStatusDto(RobotStatusEntity entity) {
        return new RobotStatusDto(
                entity.getId(),
                entity.getCreatedAt(),
                entity.getUpdatedAt(),
                entity.getSource(),
                entity.getSyncState(),
                entity.getRobotName(),
                entity.getRole(),
                entity.getBatteryPct(),
                entity.getOperationalStatus(),
                entity.getLastCommunicationAt(),
                entity.getAvailableSensors(),
                entity.getWarnings(),
                entity.getSnakeDetectionNote(),
                entity.getAssistanceState()
        );
    }

    public RobotTelemetryDto toTelemetryDto(RobotTelemetryEntity entity) {
        return new RobotTelemetryDto(
                entity.getId(),
                entity.getCreatedAt(),
                entity.getUpdatedAt(),
                entity.getSource(),
                entity.getSyncState(),
                entity.getRobotName(),
                entity.getBatteryPct(),
                entity.getSpeedKmh(),
                entity.getInternalTempC(),
                entity.getSignalStrengthPct(),
                entity.getSector(),
                entity.getSnakeAlertDetected(),
                entity.getRecordedAt()
        );
    }
}
