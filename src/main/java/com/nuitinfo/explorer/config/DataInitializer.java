package com.nuitinfo.explorer.config;

import com.nuitinfo.explorer.domain.entity.ExpeditionEntity;
import com.nuitinfo.explorer.domain.entity.GeoPositionEntity;
import com.nuitinfo.explorer.domain.entity.HealthMeasurementEntity;
import com.nuitinfo.explorer.domain.entity.PlannedTaskEntity;
import com.nuitinfo.explorer.domain.entity.ResourceItemEntity;
import com.nuitinfo.explorer.domain.entity.RobotStatusEntity;
import com.nuitinfo.explorer.domain.entity.TaskChecklistStep;
import com.nuitinfo.explorer.domain.entity.UserEntity;
import com.nuitinfo.explorer.domain.entity.VigilanceComponents;
import com.nuitinfo.explorer.domain.entity.VigilanceScoreEntity;
import com.nuitinfo.explorer.domain.enums.ActivityLevel;
import com.nuitinfo.explorer.domain.enums.EntitySource;
import com.nuitinfo.explorer.domain.enums.GeoEntityType;
import com.nuitinfo.explorer.domain.enums.Qrx16AssistanceState;
import com.nuitinfo.explorer.domain.enums.ResourceCategory;
import com.nuitinfo.explorer.domain.enums.RobotOperationalStatus;
import com.nuitinfo.explorer.domain.enums.TaskCategory;
import com.nuitinfo.explorer.domain.enums.TaskPriority;
import com.nuitinfo.explorer.domain.enums.TaskRecurrence;
import com.nuitinfo.explorer.domain.enums.TaskStatus;
import com.nuitinfo.explorer.domain.enums.UserRole;
import com.nuitinfo.explorer.repository.ExpeditionRepository;
import com.nuitinfo.explorer.repository.GeoPositionRepository;
import com.nuitinfo.explorer.repository.HealthMeasurementRepository;
import com.nuitinfo.explorer.repository.PlannedTaskRepository;
import com.nuitinfo.explorer.repository.ResourceItemRepository;
import com.nuitinfo.explorer.repository.RobotStatusRepository;
import com.nuitinfo.explorer.repository.UserRepository;
import com.nuitinfo.explorer.repository.VigilanceScoreRepository;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "app.seed.enabled", havingValue = "true")
public class DataInitializer implements CommandLineRunner {

    private final UserRepository userRepository;
    private final ExpeditionRepository expeditionRepository;
    private final ResourceItemRepository resourceRepository;
    private final RobotStatusRepository robotRepository;
    private final GeoPositionRepository geoRepository;
    private final HealthMeasurementRepository healthRepository;
    private final VigilanceScoreRepository vigilanceRepository;
    private final PlannedTaskRepository taskRepository;
    private final PasswordEncoder passwordEncoder;

    public DataInitializer(UserRepository userRepository,
                           ExpeditionRepository expeditionRepository,
                           ResourceItemRepository resourceRepository,
                           RobotStatusRepository robotRepository,
                           GeoPositionRepository geoRepository,
                           HealthMeasurementRepository healthRepository,
                           VigilanceScoreRepository vigilanceRepository,
                           PlannedTaskRepository taskRepository,
                           PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.expeditionRepository = expeditionRepository;
        this.resourceRepository = resourceRepository;
        this.robotRepository = robotRepository;
        this.geoRepository = geoRepository;
        this.healthRepository = healthRepository;
        this.vigilanceRepository = vigilanceRepository;
        this.taskRepository = taskRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) {
        seedUsers();
        if (expeditionRepository.count() > 0) {
            return;
        }

        Instant now = Instant.now();
        ExpeditionEntity exp = new ExpeditionEntity();
        exp.setName("Expédition Namib — Secteur Sossusvlei");
        exp.setSector("Dunes Centrales (-24.7, 15.3)");
        exp.setDayNumber(4);
        exp.setAmbientTempC(36.5);
        exp.setStartedAt(now.minus(3, ChronoUnit.DAYS));
        exp.setLastSyncAt(now);
        exp.setSimulated(true);
        exp = expeditionRepository.save(exp);

        UUID expId = exp.getId();
        seedResources(expId);
        seedRobots(expId, now);
        seedPositions(expId, now);
        seedHealthAndVigilance(expId, now);
        seedTasks(expId, now);
    }

    private void seedUsers() {
        createUserIfMissing("explorer@namib.org", "Alex Mercer", UserRole.EXPLORER, "AM");
        createUserIfMissing("operator@namib.org", "Star Command QG", UserRole.REMOTE_OPERATOR, "QG");
        createUserIfMissing("admin@namib.org", "Admin Mission", UserRole.ADMIN, "AD");
    }

    private void createUserIfMissing(String email, String name, UserRole role, String initials) {
        if (userRepository.findByEmailIgnoreCase(email).isPresent()) {
            return;
        }
        UserEntity user = new UserEntity();
        user.setEmail(email);
        user.setName(name);
        user.setPasswordHash(passwordEncoder.encode("demo"));
        user.setRole(role);
        user.setInitials(initials);
        user.setSimulated(true);
        user.setActive(true);
        userRepository.save(user);
    }

    private void seedResources(UUID expId) {
        saveResource(expId, "Eau potable", ResourceCategory.WATER, 28.0, 50.0, 8.0, "L", 4.5,
                "Base 4.5 L/jour selon activité et chaleur");
        saveResource(expId, "Rations lyophilisées", ResourceCategory.FOOD, 12.0, 20.0, 4.0, "j", 1.0,
                "1 ration complète par jour");
        saveResource(expId, "Station solaire camp", ResourceCategory.ENERGY, 78.0, 100.0, 25.0, "%", 15.0,
                "Consommation camp & recharge robots");
        saveResource(expId, "Batteries portables", ResourceCategory.BATTERY, 82.0, 100.0, 20.0, "%", 12.0,
                "Radio, balise GPS et capteurs");
        saveResource(expId, "Kit médical & électrolytes", ResourceCategory.MEDICAL, 90.0, 100.0, 40.0, "%", 2.0,
                "Réhydratation & premiers secours");
        saveResource(expId, "Équipement terrain", ResourceCategory.EQUIPMENT, 95.0, 100.0, 50.0, "%", 1.0,
                "Intégrité abri, filtres et sangles");
    }

    private void saveResource(UUID expId, String name, ResourceCategory cat, double qty, double max,
                              double min, String unit, double daily, String note) {
        ResourceItemEntity item = new ResourceItemEntity();
        item.setExpeditionId(expId);
        item.setSource(EntitySource.SIMULATED);
        item.setName(name);
        item.setCategory(cat);
        item.setQuantity(qty);
        item.setMaxQuantity(max);
        item.setMinThreshold(min);
        item.setUnit(unit);
        item.setDailyConsumption(daily);
        item.setAssumptionNote(note);
        resourceRepository.save(item);
    }

    private void seedRobots(UUID expId, Instant now) {
        RobotStatusEntity qrx16 = new RobotStatusEntity();
        qrx16.setExpeditionId(expId);
        qrx16.setSource(EntitySource.ROBOT);
        qrx16.setRobotName("QrX16");
        qrx16.setRole("Robot 4x4 de transport & assistance");
        qrx16.setBatteryPct(84);
        qrx16.setOperationalStatus(RobotOperationalStatus.NOMINAL);
        qrx16.setLastCommunicationAt(now);
        qrx16.setAvailableSensors(List.of("GPS", "LIDAR", "BATTERY", "TEMP"));
        qrx16.setWarnings(List.of());
        qrx16.setAssistanceState(Qrx16AssistanceState.IDLE);
        robotRepository.save(qrx16);

        RobotStatusEntity ch2019 = new RobotStatusEntity();
        ch2019.setExpeditionId(expId);
        ch2019.setSource(EntitySource.ROBOT);
        ch2019.setRobotName("CH2019");
        ch2019.setRole("Robot éclaireur multi-capteurs & faune");
        ch2019.setBatteryPct(72);
        ch2019.setOperationalStatus(RobotOperationalStatus.NOMINAL);
        ch2019.setLastCommunicationAt(now);
        ch2019.setAvailableSensors(List.of("THERMAL", "SNAKE_VISION", "WEATHER", "GPS"));
        ch2019.setWarnings(List.of());
        robotRepository.save(ch2019);
    }

    private void seedPositions(UUID expId, Instant now) {
        savePosition(expId, "camp-01", GeoEntityType.BASE_CAMP, "Camp de base Namib", -24.7000, 15.3000, now);
        savePosition(expId, "exp-01", GeoEntityType.EXPLORER, "Explorateur", -24.7012, 15.3018, now);
        savePosition(expId, "robot-qrx16", GeoEntityType.ROBOT_4X4, "QrX16 (4x4)", -24.7005, 15.3009, now);
        savePosition(expId, "robot-ch2019", GeoEntityType.ROBOT_SENSOR, "CH2019 (Capteurs)", -24.7020, 15.3025, now);
    }

    private void savePosition(UUID expId, String entityId, GeoEntityType type, String label,
                              double lat, double lon, Instant now) {
        GeoPositionEntity pos = new GeoPositionEntity();
        pos.setExpeditionId(expId);
        pos.setSource(EntitySource.SIMULATED);
        pos.setEntityId(entityId);
        pos.setEntityType(type);
        pos.setLabel(label);
        pos.setLatitude(lat);
        pos.setLongitude(lon);
        pos.setAltitudeM(420.0);
        pos.setAccuracyM(4.0);
        pos.setRecordedAt(now);
        geoRepository.save(pos);
    }

    private void seedHealthAndVigilance(UUID expId, Instant now) {
        HealthMeasurementEntity health = new HealthMeasurementEntity();
        health.setExpeditionId(expId);
        health.setSource(EntitySource.MOBILE);
        health.setHeartRateBpm(78);
        health.setBodyTempC(36.9);
        health.setActivityLevel(ActivityLevel.MODERATE);
        health.setHydrationEstimatePct(74);
        health.setFatigueLevel(2);
        health.setSymptoms(List.of());
        health.setNotes("État nominal en début de matinée");
        health.setRecordedAt(now);
        healthRepository.save(health);

        VigilanceScoreEntity vig = new VigilanceScoreEntity();
        vig.setExpeditionId(expId);
        vig.setSource(EntitySource.MOBILE);
        vig.setOriginSource(EntitySource.MOBILE);
        vig.setScore(78);
        vig.setComponents(new VigilanceComponents(82, 76, 80, 75, 74));
        vig.setTimestamp(now);
        vig.setImmobilityDetected(false);
        vig.setSourceLabel("Source : application mobile");
        vigilanceRepository.save(vig);
    }

    private void seedTasks(UUID expId, Instant now) {
        PlannedTaskEntity t1 = new PlannedTaskEntity();
        t1.setExpeditionId(expId);
        t1.setSource(EntitySource.SIMULATED);
        t1.setTitle("Vérification panneaux solaires & batterie QrX16");
        t1.setCategory(TaskCategory.ENERGIE);
        t1.setRecurrence(TaskRecurrence.DAILY);
        t1.setDueAt(now.plus(3, ChronoUnit.HOURS));
        t1.setStatus(TaskStatus.A_FAIRE);
        t1.setPriority(TaskPriority.HIGH);
        t1.setSteps(List.of(
                new TaskChecklistStep("step-1", "Dépoussiérer les panneaux", false),
                new TaskChecklistStep("step-2", "Contrôler tension batterie QrX16", false)
        ));
        taskRepository.save(t1);
    }
}
