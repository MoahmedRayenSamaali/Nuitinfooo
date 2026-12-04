package com.nuitinfo.explorer;

import static org.assertj.core.api.Assertions.assertThat;

import com.nuitinfo.explorer.domain.entity.PlannedTaskEntity;
import com.nuitinfo.explorer.domain.entity.ResourceItemEntity;
import com.nuitinfo.explorer.domain.enums.OutingDifficulty;
import com.nuitinfo.explorer.domain.enums.ResourceCategory;
import com.nuitinfo.explorer.domain.enums.RuleOperator;
import com.nuitinfo.explorer.domain.enums.StatusLevel;
import com.nuitinfo.explorer.domain.enums.TaskStatus;
import com.nuitinfo.explorer.dto.AlertDtos.RuleConditionGroupDto;
import com.nuitinfo.explorer.dto.AlertDtos.RuleConditionLeafDto;
import com.nuitinfo.explorer.service.AlertRuleEngineService;
import com.nuitinfo.explorer.service.OutingService;
import com.nuitinfo.explorer.service.ResourceService;
import com.nuitinfo.explorer.service.TaskService;
import com.nuitinfo.explorer.service.WeatherService;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class BusinessRulesTest {

    @Test
    void outingWaterAndRationsFormulaMatchesSpec() {
        // 4h, MODERATE (1.25), 42C (>40 => +0.25) -> 4 * 0.75 * 1.25 = 3.75 L
        assertThat(OutingService.computeWaterLiters(4, OutingDifficulty.MODERATE, 42.0)).isEqualTo(3.75);
        // 3h, EASY (1.0), 30C -> 3 * 0.5 * 1.0 = 1.5 L
        assertThat(OutingService.computeWaterLiters(3, OutingDifficulty.EASY, 30.0)).isEqualTo(1.5);
        assertThat(OutingService.computeFoodRations(3)).isEqualTo(2);
    }

    @Test
    void resourceAutonomyCalculatesHoursForWaterAndDaysForOthers() {
        ResourceItemEntity water = new ResourceItemEntity();
        water.setCategory(ResourceCategory.WATER);
        water.setQuantity(12.0);
        water.setDailyConsumption(4.8); // 0.2 L/h -> 60.0 hours
        assertThat(ResourceService.computeAutonomyHours(water)).isEqualTo(60.0);

        ResourceItemEntity food = new ResourceItemEntity();
        food.setCategory(ResourceCategory.FOOD);
        food.setQuantity(9.0);
        food.setDailyConsumption(1.5);
        assertThat(ResourceService.computeAutonomyHours(food)).isNull();
        assertThat(ResourceService.computeAutonomyDays(food)).isEqualTo(6.0);
    }

    @Test
    void heatRiskIndexAndLevelMatchSpec() {
        double index = WeatherService.computeHeatRiskIndex(41.0, 45.0);
        assertThat(index).isEqualTo(45.5);
        assertThat(WeatherService.computeHeatRiskLevel(index, 41.0)).isEqualTo(StatusLevel.CRITICAL);
        assertThat(WeatherService.computeHeatRiskLevel(38.0, 36.0)).isEqualTo(StatusLevel.WARNING);
        assertThat(WeatherService.computeHeatRiskLevel(34.0, 32.0)).isEqualTo(StatusLevel.OK);

        WeatherService ws = new WeatherService(-24.7, 15.3);
        var snapshot = ws.getCurrentWeather();
        assertThat(snapshot.hourlyForecast24h()).isNotEmpty();
        var pt = snapshot.hourlyForecast24h().getFirst();
        assertThat(pt.humidityPct()).isNotNull();
        assertThat(pt.uvIndex()).isNotNull();
        assertThat(pt.weatherCode()).isNotNull();
        assertThat(pt.precipitationProbPct()).isNotNull();
    }

    @Test
    void taskStatusComputesOverdueDynamically() {
        Instant now = Instant.now();
        PlannedTaskEntity overdue = new PlannedTaskEntity();
        overdue.setStatus(TaskStatus.A_FAIRE);
        overdue.setDueAt(now.minus(1, ChronoUnit.HOURS));
        assertThat(TaskService.computeTaskStatus(overdue, now)).isEqualTo(TaskStatus.EN_RETARD);

        overdue.setCompletedAt(now);
        assertThat(TaskService.computeTaskStatus(overdue, now)).isEqualTo(TaskStatus.FAIT);
    }

    @Test
    void astRuleEngineEvaluatesAllAndAnyGroupsSafely() {
        RuleConditionGroupDto heatstroke = new RuleConditionGroupDto(
                List.of(
                        new RuleConditionLeafDto("physio.bodyTemp", RuleOperator.GT, 38.5),
                        new RuleConditionLeafDto("camp.temp", RuleOperator.GT, 45)
                ),
                null
        );
        assertThat(AlertRuleEngineService.matchesGroup(heatstroke,
                Map.of("physio.bodyTemp", 39.0, "camp.temp", 46.0))).isTrue();
        assertThat(AlertRuleEngineService.matchesGroup(heatstroke,
                Map.of("physio.bodyTemp", 38.0, "camp.temp", 46.0))).isFalse();

        RuleConditionGroupDto lowBattery = new RuleConditionGroupDto(
                null,
                List.of(
                        new RuleConditionLeafDto("robots.qrx16.battery", RuleOperator.LT, 20),
                        new RuleConditionLeafDto("robots.ch2019.battery", RuleOperator.LT, 20)
                )
        );
        assertThat(AlertRuleEngineService.matchesGroup(lowBattery,
                Map.of("robots.qrx16.battery", 80, "robots.ch2019.battery", 15))).isTrue();
    }
}
