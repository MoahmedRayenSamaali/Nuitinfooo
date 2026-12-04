package com.nuitinfo.explorer.service;

import com.nuitinfo.explorer.domain.entity.AlertEntity;
import com.nuitinfo.explorer.domain.entity.ExpeditionEntity;
import com.nuitinfo.explorer.domain.entity.GeoPositionEntity;
import com.nuitinfo.explorer.domain.entity.HealthMeasurementEntity;
import com.nuitinfo.explorer.domain.entity.RobotStatusEntity;
import com.nuitinfo.explorer.domain.entity.RobotTelemetryEntity;
import com.nuitinfo.explorer.domain.entity.VigilanceScoreEntity;
import com.nuitinfo.explorer.domain.enums.EntitySource;
import com.nuitinfo.explorer.domain.enums.RuleOperator;
import com.nuitinfo.explorer.dto.AlertDtos.AlertDto;
import com.nuitinfo.explorer.dto.AlertDtos.AlertRuleDto;
import com.nuitinfo.explorer.dto.AlertDtos.CreateAlertRequest;
import com.nuitinfo.explorer.dto.AlertDtos.RuleConditionGroupDto;
import com.nuitinfo.explorer.dto.AlertDtos.RuleConditionLeafDto;
import com.nuitinfo.explorer.repository.AlertRepository;
import com.nuitinfo.explorer.repository.GeoPositionRepository;
import com.nuitinfo.explorer.repository.HealthMeasurementRepository;
import com.nuitinfo.explorer.repository.RobotStatusRepository;
import com.nuitinfo.explorer.repository.RobotTelemetryRepository;
import com.nuitinfo.explorer.repository.VigilanceScoreRepository;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AlertRuleEngineService {

    private final AlertService alertService;
    private final AlertRepository alertRepository;
    private final ExpeditionService expeditionService;
    private final HealthMeasurementRepository healthRepository;
    private final RobotStatusRepository robotStatusRepository;
    private final RobotTelemetryRepository robotTelemetryRepository;
    private final GeoPositionRepository geoPositionRepository;
    private final VigilanceScoreRepository vigilanceRepository;
    private final ResourceService resourceService;
    private final TaskService taskService;
    private final WeatherService weatherService;
    private final int antiRepeatMinutes;

    public AlertRuleEngineService(AlertService alertService,
                                  AlertRepository alertRepository,
                                  ExpeditionService expeditionService,
                                  HealthMeasurementRepository healthRepository,
                                  RobotStatusRepository robotStatusRepository,
                                  RobotTelemetryRepository robotTelemetryRepository,
                                  GeoPositionRepository geoPositionRepository,
                                  VigilanceScoreRepository vigilanceRepository,
                                  ResourceService resourceService,
                                  TaskService taskService,
                                  WeatherService weatherService,
                                  @Value("${app.alerts.anti-repeat-minutes:10}") int antiRepeatMinutes) {
        this.alertService = alertService;
        this.alertRepository = alertRepository;
        this.expeditionService = expeditionService;
        this.healthRepository = healthRepository;
        this.robotStatusRepository = robotStatusRepository;
        this.robotTelemetryRepository = robotTelemetryRepository;
        this.geoPositionRepository = geoPositionRepository;
        this.vigilanceRepository = vigilanceRepository;
        this.resourceService = resourceService;
        this.taskService = taskService;
        this.weatherService = weatherService;
        this.antiRepeatMinutes = antiRepeatMinutes;
    }

    @Scheduled(fixedDelay = 30000)
    @Transactional
    public List<AlertDto> evaluateCurrentExpedition() {
        ExpeditionEntity exp;
        try {
            exp = expeditionService.requireCurrentExpedition();
        } catch (Exception ex) {
            return List.of();
        }
        Map<String, Object> context = buildRuleContext(exp);
        return evaluateRules(exp.getId(), context);
    }

    @Transactional
    public List<AlertDto> evaluateRules(UUID expeditionId, Map<String, Object> context) {
        List<AlertDto> triggered = new ArrayList<>();
        Instant repeatCutoff = Instant.now().minus(Duration.ofMinutes(antiRepeatMinutes));

        for (AlertRuleDto rule : alertService.getRules()) {
            if (matchesGroup(rule.conditions(), context)) {
                Optional<AlertEntity> recent = alertRepository
                        .findFirstByExpeditionIdAndRuleIdAndCreatedAtAfterOrderByCreatedAtDesc(
                                expeditionId, rule.id(), repeatCutoff);
                if (recent.isEmpty()) {
                    AlertDto dto = alertService.triggerAlert(new CreateAlertRequest(
                            null,
                            EntitySource.WEB,
                            rule.id(),
                            rule.type(),
                            rule.level(),
                            null,
                            rule.title(),
                            rule.message(),
                            rule.recommendedAction(),
                            "Moteur de règles serveur"
                    ));
                    triggered.add(dto);
                }
            }
        }
        return triggered;
    }

    public Map<String, Object> buildRuleContext(ExpeditionEntity exp) {
        Map<String, Object> ctx = new HashMap<>();
        UUID expId = exp.getId();

        ctx.put("camp.temp", exp.getAmbientTempC());

        healthRepository.findFirstByExpeditionIdOrderByRecordedAtDesc(expId).ifPresent(h -> {
            if (h.getBodyTempC() != null) {
                ctx.put("physio.bodyTemp", h.getBodyTempC());
            }
            ctx.put("physio.heartRate", h.getHeartRateBpm());
        });

        robotStatusRepository.findByExpeditionIdAndRobotName(expId, "QrX16")
                .ifPresent(r -> ctx.put("robots.qrx16.battery", r.getBatteryPct()));
        robotStatusRepository.findByExpeditionIdAndRobotName(expId, "CH2019")
                .ifPresent(r -> ctx.put("robots.ch2019.battery", r.getBatteryPct()));

        boolean snakeDetected = robotTelemetryRepository
                .findFirstByExpeditionIdAndRobotNameOrderByRecordedAtDesc(expId, "CH2019")
                .map(RobotTelemetryEntity::getSnakeAlertDetected)
                .orElse(false);
        ctx.put("robots.ch2019.snakeDetected", snakeDetected);

        ctx.put("weather.gust3h", weatherService.getMaxGust3h());
        ctx.put("resources.waterHoursLeft", resourceService.computeWaterHoursLeft(expId));

        vigilanceRepository.findFirstByExpeditionIdOrderByTimestampDesc(expId)
                .ifPresent(v -> ctx.put("mobile.vigilanceScore", v.getScore()));

        Optional<GeoPositionEntity> explorerPos = geoPositionRepository
                .findFirstByExpeditionIdAndEntityIdOrderByRecordedAtDesc(expId, "exp-01");
        if (explorerPos.isPresent()) {
            long lostMinutes = Duration.between(explorerPos.get().getRecordedAt(), Instant.now()).toMinutes();
            ctx.put("mobile.gpsLostMinutes", Math.max(0L, lostMinutes));
        }

        ctx.put("tasks.overdueCount", taskService.countOverdueTasks(expId));
        return ctx;
    }

    public static boolean matchesGroup(RuleConditionGroupDto group, Map<String, Object> context) {
        if (group == null) {
            return false;
        }
        boolean hasAll = group.all() != null && !group.all().isEmpty();
        boolean hasAny = group.any() != null && !group.any().isEmpty();
        if (!hasAll && !hasAny) {
            return false;
        }
        if (hasAll) {
            for (RuleConditionLeafDto leaf : group.all()) {
                if (!matchesLeaf(leaf, context)) {
                    return false;
                }
            }
        }
        if (hasAny) {
            boolean anyMatched = false;
            for (RuleConditionLeafDto leaf : group.any()) {
                if (matchesLeaf(leaf, context)) {
                    anyMatched = true;
                    break;
                }
            }
            if (!anyMatched) {
                return false;
            }
        }
        return true;
    }

    public static boolean matchesLeaf(RuleConditionLeafDto leaf, Map<String, Object> context) {
        if (leaf == null || leaf.field() == null || leaf.op() == null) {
            return false;
        }
        Object actual = context.get(leaf.field());
        Object expected = leaf.value();
        if (actual == null || expected == null) {
            return false;
        }

        if (actual instanceof Number actualNum && expected instanceof Number expectedNum) {
            double a = actualNum.doubleValue();
            double b = expectedNum.doubleValue();
            return switch (leaf.op()) {
                case GT -> a > b;
                case GTE -> a >= b;
                case LT -> a < b;
                case LTE -> a <= b;
                case EQ -> Double.compare(a, b) == 0;
                case NEQ -> Double.compare(a, b) != 0;
            };
        }

        if (leaf.op() == RuleOperator.EQ) {
            return Objects.equals(actual, expected);
        }
        if (leaf.op() == RuleOperator.NEQ) {
            return !Objects.equals(actual, expected);
        }
        return false;
    }
}
