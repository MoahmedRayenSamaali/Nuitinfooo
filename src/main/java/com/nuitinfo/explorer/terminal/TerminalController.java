package com.nuitinfo.explorer.terminal;

import com.nuitinfo.explorer.domain.entity.AuditLogEntity;
import com.nuitinfo.explorer.domain.enums.ActivityLevel;
import com.nuitinfo.explorer.domain.enums.AlertSeverity;
import com.nuitinfo.explorer.domain.enums.AlertType;
import com.nuitinfo.explorer.domain.enums.AlertWorkflowStatus;
import com.nuitinfo.explorer.domain.enums.EntitySource;
import com.nuitinfo.explorer.domain.enums.OutingDifficulty;
import com.nuitinfo.explorer.domain.enums.OutingMode;
import com.nuitinfo.explorer.domain.enums.OutingStatus;
import com.nuitinfo.explorer.domain.enums.SenderRole;
import com.nuitinfo.explorer.domain.enums.TaskCategory;
import com.nuitinfo.explorer.domain.enums.TaskPriority;
import com.nuitinfo.explorer.domain.enums.TaskRecurrence;
import com.nuitinfo.explorer.dto.AlertDtos.*;
import com.nuitinfo.explorer.dto.AuthDtos.*;
import com.nuitinfo.explorer.dto.ExpeditionSummaryDto;
import com.nuitinfo.explorer.dto.OperationsDtos.*;
import com.nuitinfo.explorer.dto.TelemetryDtos.*;
import com.nuitinfo.explorer.repository.AlertRepository;
import com.nuitinfo.explorer.repository.AuditLogRepository;
import com.nuitinfo.explorer.repository.EmergencyEventRepository;
import com.nuitinfo.explorer.repository.PlannedTaskRepository;
import com.nuitinfo.explorer.repository.ResourceItemRepository;
import com.nuitinfo.explorer.repository.RobotStatusRepository;
import com.nuitinfo.explorer.security.UserPrincipal;
import com.nuitinfo.explorer.service.AlertService;
import com.nuitinfo.explorer.service.AssistanceService;
import com.nuitinfo.explorer.service.AuditLogService;
import com.nuitinfo.explorer.service.AuthService;
import com.nuitinfo.explorer.service.EmergencyService;
import com.nuitinfo.explorer.service.ExpeditionService;
import com.nuitinfo.explorer.service.HealthService;
import com.nuitinfo.explorer.service.LocationService;
import com.nuitinfo.explorer.service.OutingService;
import com.nuitinfo.explorer.service.ResourceService;
import com.nuitinfo.explorer.service.RobotService;
import com.nuitinfo.explorer.service.TaskService;
import com.nuitinfo.explorer.service.VigilanceService;
import com.nuitinfo.explorer.service.WeatherService;
import jakarta.servlet.http.HttpServletRequest;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Dual-interface Terminal Mode controller exposing real Explorer Assistant (Namib)
 * features over HTTP/curl using the existing backend services and database.
 */
@RestController
public class TerminalController {

    private static final MediaType TEXT_PLAIN_UTF8 = MediaType.parseMediaType("text/plain; charset=utf-8");

    private final TerminalClientDetector detector;
    private final AuthService authService;
    private final ExpeditionService expeditionService;
    private final WeatherService weatherService;
    private final AlertService alertService;
    private final TaskService taskService;
    private final ResourceService resourceService;
    private final RobotService robotService;
    private final OutingService outingService;
    private final HealthService healthService;
    private final VigilanceService vigilanceService;
    private final EmergencyService emergencyService;
    private final LocationService locationService;
    private final AssistanceService assistanceService;
    private final AuditLogService auditLogService;
    private final AuditLogRepository auditLogRepository;
    private final AlertRepository alertRepository;
    private final PlannedTaskRepository taskRepository;
    private final ResourceItemRepository resourceRepository;
    private final RobotStatusRepository robotRepository;
    private final EmergencyEventRepository emergencyRepository;

    public TerminalController(
            TerminalClientDetector detector,
            AuthService authService,
            ExpeditionService expeditionService,
            WeatherService weatherService,
            AlertService alertService,
            TaskService taskService,
            ResourceService resourceService,
            RobotService robotService,
            OutingService outingService,
            HealthService healthService,
            VigilanceService vigilanceService,
            EmergencyService emergencyService,
            LocationService locationService,
            AssistanceService assistanceService,
            AuditLogService auditLogService,
            AuditLogRepository auditLogRepository,
            AlertRepository alertRepository,
            PlannedTaskRepository taskRepository,
            ResourceItemRepository resourceRepository,
            RobotStatusRepository robotRepository,
            EmergencyEventRepository emergencyRepository) {
        this.detector = detector;
        this.authService = authService;
        this.expeditionService = expeditionService;
        this.weatherService = weatherService;
        this.alertService = alertService;
        this.taskService = taskService;
        this.resourceService = resourceService;
        this.robotService = robotService;
        this.outingService = outingService;
        this.healthService = healthService;
        this.vigilanceService = vigilanceService;
        this.emergencyService = emergencyService;
        this.locationService = locationService;
        this.assistanceService = assistanceService;
        this.auditLogService = auditLogService;
        this.auditLogRepository = auditLogRepository;
        this.alertRepository = alertRepository;
        this.taskRepository = taskRepository;
        this.resourceRepository = resourceRepository;
        this.robotRepository = robotRepository;
        this.emergencyRepository = emergencyRepository;
    }

    private ResponseEntity<String> textResponse(HttpStatus status, String body) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(TEXT_PLAIN_UTF8);
        headers.add(HttpHeaders.VARY, "Accept");
        headers.add(HttpHeaders.VARY, "User-Agent");
        return new ResponseEntity<>(body, headers, status);
    }

    private ResponseEntity<String> ok(String body) {
        return textResponse(HttpStatus.OK, body);
    }

    private ResponseEntity<String> errorBox(HttpStatus status, String title, String message) {
        List<String> lines = new ArrayList<>();
        lines.add(TerminalUi.RED + TerminalUi.BOLD + "ERROR " + status.value() + ": " + TerminalUi.sanitize(message) + TerminalUi.RESET);
        lines.add("");
        lines.add("Run: curl -s <host>/help  for available commands.");
        return textResponse(status, TerminalUi.box(title, lines));
    }

    // -------------------------------------------------------------------------
    // PUBLIC: HOME & HELP & TERMINAL LOGIN
    // -------------------------------------------------------------------------

    @GetMapping("/")
    public ResponseEntity<String> home(HttpServletRequest request) {
        if (!detector.isTerminalRequest(request)) {
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.TEXT_HTML);
            headers.add(HttpHeaders.VARY, "Accept");
            headers.add(HttpHeaders.VARY, "User-Agent");
            String html = """
                    <!DOCTYPE html>
                    <html lang="en">
                    <head><meta charset="utf-8"><title>Explorer Assistant - Namib</title></head>
                    <body style="font-family:sans-serif;max-width:680px;margin:40px auto;line-height:1.6">
                      <h1>Explorer Assistant (Namib)</h1>
                      <p>Backend API is running. Use the Angular Web UI or connect via Terminal Mode:</p>
                      <pre>curl -s http://localhost:8080/</pre>
                      <p><a href="/?format=terminal">View Terminal Mode</a> | <a href="/swagger-ui.html">API Docs</a></p>
                    </body>
                    </html>
                    """;
            return new ResponseEntity<>(html, headers, HttpStatus.OK);
        }

        long alertCount = alertRepository.count();
        long taskCount = taskRepository.count();
        long resourceCount = resourceRepository.count();
        long robotCount = robotRepository.count();
        long sosCount = emergencyRepository.count();

        List<String> lines = new ArrayList<>();
        lines.add(TerminalUi.kv("STATUS", TerminalUi.statusBadge("ONLINE") + "  (Dual-Interface: Web + Terminal)"));
        lines.add("");
        lines.add(TerminalUi.WHITE + "Explorer Assistant (Namib) is a desert expedition & survival" + TerminalUi.RESET);
        lines.add(TerminalUi.WHITE + "command platform for monitoring weather, resources, tasks," + TerminalUi.RESET);
        lines.add(TerminalUi.WHITE + "alerts, robotics (QrX16), health, and SOS emergencies." + TerminalUi.RESET);
        lines.add("");
        lines.add(TerminalUi.CYAN + TerminalUi.BOLD + "LIVE DATABASE METRICS" + TerminalUi.RESET);
        lines.add(TerminalUi.kv("Alerts", String.valueOf(alertCount)));
        lines.add(TerminalUi.kv("Planned Tasks", String.valueOf(taskCount)));
        lines.add(TerminalUi.kv("Resources", String.valueOf(resourceCount)));
        lines.add(TerminalUi.kv("Robots", String.valueOf(robotCount)));
        lines.add(TerminalUi.kv("SOS Events", String.valueOf(sosCount)));
        lines.add("");
        lines.add(TerminalUi.CYAN + TerminalUi.BOLD + "NAVIGATION & COMMANDS" + TerminalUi.RESET);
        lines.add("  curl -s <host>/help          Full command & API reference");
        lines.add("  curl -s -X POST -d \"email=...&password=...\" <host>/login");
        lines.add("  curl -s -H \"Authorization: Bearer <TOKEN>\" <host>/dashboard");
        lines.add("  Routes: /dashboard /alerts /tasks /resources /robots /outings");
        lines.add("          /health /vigilance /emergencies /weather /locations /assistance");

        return ok(TerminalUi.box("EXPLORER ASSISTANT - NAMIB (TERMINAL)", lines));
    }

    @GetMapping("/help")
    public ResponseEntity<String> help() {
        List<String> lines = new ArrayList<>();
        lines.add(TerminalUi.CYAN + TerminalUi.BOLD + "AUTHENTICATION" + TerminalUi.RESET);
        lines.add("  POST /login                  email=...&password=... -> returns JWT");
        lines.add("  Pass header: -H \"Authorization: Bearer <JWT>\" on protected routes");
        lines.add("");
        lines.add(TerminalUi.CYAN + TerminalUi.BOLD + "READ ROUTES (GET)" + TerminalUi.RESET);
        lines.add("  GET /                        Public home screen & live counts");
        lines.add("  GET /help                    This help reference");
        lines.add("  GET /dashboard               Live expedition, weather & audit log");
        lines.add("  GET /alerts                  List expedition alerts");
        lines.add("  GET /tasks                   List planned tasks");
        lines.add("  GET /resources               List water, food & supply levels");
        lines.add("  GET /robots                  List robots (QrX16) & status");
        lines.add("  GET /outings                 List desert outings");
        lines.add("  GET /health                  List health measurements");
        lines.add("  GET /vigilance               View vigilance scores");
        lines.add("  GET /emergencies             List SOS emergency events");
        lines.add("  GET /weather                 Current Namib weather");
        lines.add("  GET /locations               Current & recent GPS positions");
        lines.add("  GET /assistance              List assistance messages");
        lines.add("");
        lines.add(TerminalUi.CYAN + TerminalUi.BOLD + "WRITE OPERATIONS (POST / PATCH / DELETE)" + TerminalUi.RESET);
        lines.add("  POST   /alerts               title=...&message=...&severity=WARN");
        lines.add("  PATCH  /alerts/{id}/acknowledge   |  PATCH /alerts/{id}/resolve");
        lines.add("  POST   /tasks                title=...&priority=HIGH&category=WATER");
        lines.add("  PATCH  /tasks/{id}/complete  |  DELETE /tasks/{id}");
        lines.add("  POST   /resources/{id}/consume    quantity=2.5");
        lines.add("  POST   /robots/QrX16/assist  Request QrX16 robot assistance");
        lines.add("  POST   /outings              title=...&durationHours=2&difficulty=MEDIUM");
        lines.add("  POST   /outings/{id}/start   Start a planned outing");
        lines.add("  POST   /health               heartRate=78&hydrationPct=82&bodyTempC=36.8");
        lines.add("  POST   /emergencies          reason=...&notes=...");
        lines.add("  PATCH  /emergencies/{id}/acknowledge");
        lines.add("  POST   /assistance           content=...");

        return ok(TerminalUi.box("TERMINAL MODE - HELP REFERENCE", lines));
    }

    @PostMapping("/login")
    public ResponseEntity<String> login(
            @RequestParam(required = false) String email,
            @RequestParam(required = false) String password) {
        if (email == null || email.isBlank() || password == null || password.isBlank()) {
            return errorBox(HttpStatus.BAD_REQUEST, "LOGIN FAILED", "Both 'email' and 'password' parameters are required.");
        }
        try {
            LoginResponse res = authService.login(new LoginRequest(email, password));
            auditLogService.logAnonymous(email, "TERMINAL_LOGIN", "Source: TERMINAL");
            List<String> lines = new ArrayList<>();
            lines.add(TerminalUi.GREEN + "Authentication successful." + TerminalUi.RESET);
            lines.add(TerminalUi.kv("User", TerminalUi.sanitize(res.user().email())));
            lines.add(TerminalUi.kv("Role", res.user().role().name()));
            lines.add("");
            lines.add("JWT Token (use in Authorization: Bearer <token>):");
            lines.add(res.token());
            return ok(TerminalUi.box("TERMINAL LOGIN", lines));
        } catch (Exception ex) {
            return errorBox(HttpStatus.UNAUTHORIZED, "LOGIN FAILED", "Invalid credentials.");
        }
    }

    // -------------------------------------------------------------------------
    // PROTECTED: DASHBOARD
    // -------------------------------------------------------------------------

    @GetMapping("/dashboard")
    public ResponseEntity<String> dashboard() {
        ExpeditionSummaryDto exp = expeditionService.getCurrentSummary();
        WeatherSnapshotDto weather = weatherService.getCurrentWeather();
        List<AlertDto> alerts = alertService.listAlerts(null, null, null);
        List<PlannedTaskDto> tasks = taskService.listTasks(null);
        List<ResourceItemDto> resources = resourceService.listResources();
        List<RobotStatusDto> robots = robotService.listRobots();
        List<VigilanceScoreDto> vigilance = vigilanceService.listScores(1);

        long doneTasks = tasks.stream().filter(t -> "DONE".equalsIgnoreCase(t.status().name())).count();
        long openAlerts = alerts.stream().filter(a -> !"RESOLVED".equalsIgnoreCase(a.status().name())).count();

        List<String> lines = new ArrayList<>();
        lines.add(TerminalUi.kv("Expedition", TerminalUi.sanitize(exp.name())));
        lines.add(TerminalUi.kv("Global Status", TerminalUi.statusBadge(exp.globalStatus().name())));
        lines.add(TerminalUi.kv("Weather", String.format("%.1fC | Wind %.1f km/h | %s",
                weather.currentTempC(), weather.windKmh(), weather.heatRiskLevel().name())));
        if (!vigilance.isEmpty()) {
            lines.add(TerminalUi.kv("Vigilance Score", vigilance.get(0).score() + "/100"));
        }
        lines.add("");
        lines.add(TerminalUi.kv("Open Alerts", String.valueOf(openAlerts)));
        lines.add(TerminalUi.kv("Tasks Progress", TerminalUi.progressBar(doneTasks, Math.max(1, tasks.size()), 24)
                + " (" + doneTasks + "/" + tasks.size() + ")"));
        lines.add(TerminalUi.kv("Resources Tracked", String.valueOf(resources.size())));
        lines.add(TerminalUi.kv("Robots Online", String.valueOf(robots.size())));
        lines.add("");
        lines.add(TerminalUi.CYAN + TerminalUi.BOLD + "RECENT ACTIVITY (WEB & TERMINAL)" + TerminalUi.RESET);
        List<AuditLogEntity> logs = auditLogRepository.findAll(
                PageRequest.of(0, 5, Sort.by(Sort.Direction.DESC, "createdAt"))).getContent();
        if (logs.isEmpty()) {
            lines.add("  No recent audit entries.");
        } else {
            for (AuditLogEntity log : logs) {
                String origin = (log.getAction() != null && log.getAction().startsWith("TERMINAL"))
                        ? "[TERM]" : "[WEB] ";
                String actor = log.getActorEmail() != null ? log.getActorEmail() : "system";
                lines.add("  " + origin + " " + TerminalUi.sanitize(log.getAction())
                        + " by " + TerminalUi.sanitize(actor));
            }
        }
        return ok(TerminalUi.box("EXPEDITION DASHBOARD", lines));
    }

    // -------------------------------------------------------------------------
    // ALERTS
    // -------------------------------------------------------------------------

    @GetMapping("/alerts")
    public ResponseEntity<String> listAlerts() {
        List<AlertDto> alerts = alertService.listAlerts(null, null, null);
        List<String> lines = new ArrayList<>();
        if (alerts.isEmpty()) {
            lines.add("No alerts recorded.");
        } else {
            List<List<String>> rows = new ArrayList<>();
            for (AlertDto a : alerts.stream().limit(15).toList()) {
                rows.add(List.of(
                        a.id().toString().substring(0, 8),
                        a.severity().name(),
                        a.status().name(),
                        TerminalUi.sanitize(a.title())
                ));
            }
            lines.addAll(TerminalUi.table(
                    List.of("ID", "SEV", "STATUS", "TITLE"),
                    rows,
                    new int[]{8, 8, 12, 43}
            ));
        }
        lines.add("");
        lines.add("POST /alerts | PATCH /alerts/{id}/acknowledge | PATCH /alerts/{id}/resolve");
        return ok(TerminalUi.box("EXPEDITION ALERTS", lines));
    }

    @PostMapping("/alerts")
    public ResponseEntity<String> createAlert(
            @RequestParam(required = false) String title,
            @RequestParam(required = false) String message,
            @RequestParam(defaultValue = "WARN") String severity) {
        if (title == null || title.isBlank() || message == null || message.isBlank()) {
            return errorBox(HttpStatus.BAD_REQUEST, "CREATE ALERT", "'title' and 'message' are required.");
        }
        AlertSeverity sev;
        try {
            sev = AlertSeverity.valueOf(severity.toUpperCase());
        } catch (IllegalArgumentException e) {
            return errorBox(HttpStatus.BAD_REQUEST, "CREATE ALERT", "Invalid severity. Use INFO, WARN, or CRITICAL.");
        }
        AlertDto created = alertService.triggerAlert(new CreateAlertRequest(
                null, EntitySource.WEB, "TERMINAL_MANUAL", AlertType.HEALTH_ALERT,
                sev, AlertWorkflowStatus.ACTIVE, title, message, "Check in Terminal", "Terminal"));
        auditLogService.log("TERMINAL_ALERT_CREATE", "ALERT", created.id().toString(), "Source: TERMINAL");
        return ok(TerminalUi.box("ALERT CREATED", List.of(
                TerminalUi.GREEN + "Alert created and persisted." + TerminalUi.RESET,
                TerminalUi.kv("ID", created.id().toString()),
                TerminalUi.kv("Severity", created.severity().name()),
                TerminalUi.kv("Title", TerminalUi.sanitize(created.title()))
        )));
    }

    @PatchMapping("/alerts/{id}/acknowledge")
    public ResponseEntity<String> acknowledgeAlert(@PathVariable String id) {
        UUID uuid = parseUuid(id);
        if (uuid == null) {
            return errorBox(HttpStatus.BAD_REQUEST, "INVALID ID", "Invalid alert UUID: " + id);
        }
        AlertDto updated = alertService.acknowledgeAlert(uuid);
        auditLogService.log("TERMINAL_ALERT_ACK", "ALERT", uuid.toString(), "Source: TERMINAL");
        return ok(TerminalUi.box("ALERT ACKNOWLEDGED", List.of(
                TerminalUi.GREEN + "Alert acknowledged." + TerminalUi.RESET,
                TerminalUi.kv("ID", updated.id().toString()),
                TerminalUi.kv("Status", updated.status().name())
        )));
    }

    @PatchMapping("/alerts/{id}/resolve")
    public ResponseEntity<String> resolveAlert(@PathVariable String id) {
        UUID uuid = parseUuid(id);
        if (uuid == null) {
            return errorBox(HttpStatus.BAD_REQUEST, "INVALID ID", "Invalid alert UUID: " + id);
        }
        AlertDto updated = alertService.resolveAlert(uuid);
        auditLogService.log("TERMINAL_ALERT_RESOLVE", "ALERT", uuid.toString(), "Source: TERMINAL");
        return ok(TerminalUi.box("ALERT RESOLVED", List.of(
                TerminalUi.GREEN + "Alert resolved." + TerminalUi.RESET,
                TerminalUi.kv("ID", updated.id().toString()),
                TerminalUi.kv("Status", updated.status().name())
        )));
    }

    // -------------------------------------------------------------------------
    // TASKS
    // -------------------------------------------------------------------------

    @GetMapping("/tasks")
    public ResponseEntity<String> listTasks() {
        List<PlannedTaskDto> tasks = taskService.listTasks(null);
        List<String> lines = new ArrayList<>();
        if (tasks.isEmpty()) {
            lines.add("No planned tasks.");
        } else {
            List<List<String>> rows = new ArrayList<>();
            for (PlannedTaskDto t : tasks.stream().limit(15).toList()) {
                rows.add(List.of(
                        t.id().toString().substring(0, 8),
                        t.priority().name(),
                        t.status().name(),
                        TerminalUi.sanitize(t.title())
                ));
            }
            lines.addAll(TerminalUi.table(
                    List.of("ID", "PRIO", "STATUS", "TITLE"),
                    rows,
                    new int[]{8, 8, 12, 43}
            ));
        }
        lines.add("");
        lines.add("POST /tasks | PATCH /tasks/{id}/complete | DELETE /tasks/{id}");
        return ok(TerminalUi.box("PLANNED TASKS", lines));
    }

    @PostMapping("/tasks")
    public ResponseEntity<String> createTask(
            @RequestParam(required = false) String title,
            @RequestParam(defaultValue = "MEDIUM") String priority,
            @RequestParam(defaultValue = "SURVIE") String category) {
        if (title == null || title.isBlank()) {
            return errorBox(HttpStatus.BAD_REQUEST, "CREATE TASK", "'title' is required.");
        }
        TaskPriority prio;
        TaskCategory cat;
        try {
            prio = TaskPriority.valueOf(priority.toUpperCase());
            cat = TaskCategory.valueOf(category.toUpperCase());
        } catch (IllegalArgumentException e) {
            return errorBox(HttpStatus.BAD_REQUEST, "CREATE TASK", "Invalid priority or category.");
        }
        PlannedTaskDto created = taskService.addTask(new CreateTaskRequest(
                null, EntitySource.WEB, title, cat, TaskRecurrence.ONCE,
                Instant.now().plusSeconds(3600), prio, List.of()));
        auditLogService.log("TERMINAL_TASK_CREATE", "TASK", created.id().toString(), "Source: TERMINAL");
        return ok(TerminalUi.box("TASK CREATED", List.of(
                TerminalUi.GREEN + "Task created and persisted." + TerminalUi.RESET,
                TerminalUi.kv("ID", created.id().toString()),
                TerminalUi.kv("Title", TerminalUi.sanitize(created.title())),
                TerminalUi.kv("Priority", created.priority().name())
        )));
    }

    @PatchMapping("/tasks/{id}/complete")
    public ResponseEntity<String> completeTask(@PathVariable String id,
                                               @RequestParam(required = false) String note) {
        UUID uuid = parseUuid(id);
        if (uuid == null) {
            return errorBox(HttpStatus.BAD_REQUEST, "INVALID ID", "Invalid task UUID: " + id);
        }
        PlannedTaskDto updated = taskService.markCompleted(uuid, note != null ? note : "Completed via Terminal");
        auditLogService.log("TERMINAL_TASK_COMPLETE", "TASK", uuid.toString(), "Source: TERMINAL");
        return ok(TerminalUi.box("TASK COMPLETED", List.of(
                TerminalUi.GREEN + "Task marked as completed." + TerminalUi.RESET,
                TerminalUi.kv("ID", updated.id().toString()),
                TerminalUi.kv("Status", updated.status().name())
        )));
    }

    @DeleteMapping("/tasks/{id}")
    public ResponseEntity<String> deleteTask(@PathVariable String id) {
        UUID uuid = parseUuid(id);
        if (uuid == null) {
            return errorBox(HttpStatus.BAD_REQUEST, "INVALID ID", "Invalid task UUID: " + id);
        }
        taskService.deleteTask(uuid);
        auditLogService.log("TERMINAL_TASK_DELETE", "TASK", uuid.toString(), "Source: TERMINAL");
        return ok(TerminalUi.box("TASK DELETED", List.of(
                TerminalUi.GREEN + "Task deleted from database." + TerminalUi.RESET,
                TerminalUi.kv("ID", uuid.toString())
        )));
    }

    // -------------------------------------------------------------------------
    // RESOURCES
    // -------------------------------------------------------------------------

    @GetMapping("/resources")
    public ResponseEntity<String> listResources() {
        List<ResourceItemDto> resources = resourceService.listResources();
        List<String> lines = new ArrayList<>();
        if (resources.isEmpty()) {
            lines.add("No resources tracked.");
        } else {
            for (ResourceItemDto r : resources) {
                String bar = TerminalUi.progressBar(r.quantity(), r.maxQuantity(), 16);
                lines.add(TerminalUi.padRight(TerminalUi.sanitize(r.name()), 20) + " "
                        + TerminalUi.padRight(String.format("%.1f/%.1f %s", r.quantity(), r.maxQuantity(), TerminalUi.sanitize(r.unit())), 18)
                        + " " + bar);
                lines.add("  ID: " + r.id());
            }
        }
        lines.add("");
        lines.add("Consume: POST /resources/{id}/consume?quantity=1.0");
        return ok(TerminalUi.box("EXPEDITION RESOURCES", lines));
    }

    @PostMapping("/resources/{id}/consume")
    public ResponseEntity<String> consumeResource(@PathVariable String id,
                                                  @RequestParam(defaultValue = "1.0") double quantity) {
        UUID uuid = parseUuid(id);
        if (uuid == null) {
            return errorBox(HttpStatus.BAD_REQUEST, "INVALID ID", "Invalid resource UUID: " + id);
        }
        ResourceItemDto updated = resourceService.consumeResource(uuid, -Math.abs(quantity));
        auditLogService.log("TERMINAL_RESOURCE_CONSUME", "RESOURCE", uuid.toString(), "Source: TERMINAL");
        return ok(TerminalUi.box("RESOURCE UPDATED", List.of(
                TerminalUi.GREEN + "Resource consumption recorded." + TerminalUi.RESET,
                TerminalUi.kv("Resource", TerminalUi.sanitize(updated.name())),
                TerminalUi.kv("Remaining", String.format("%.1f / %.1f %s", updated.quantity(), updated.maxQuantity(), updated.unit()))
        )));
    }

    // -------------------------------------------------------------------------
    // ROBOTS
    // -------------------------------------------------------------------------

    @GetMapping("/robots")
    public ResponseEntity<String> listRobots() {
        List<RobotStatusDto> robots = robotService.listRobots();
        List<String> lines = new ArrayList<>();
        if (robots.isEmpty()) {
            lines.add("No robots registered.");
        } else {
            List<List<String>> rows = new ArrayList<>();
            for (RobotStatusDto r : robots) {
                rows.add(List.of(
                        TerminalUi.sanitize(r.robotName()),
                        r.operationalStatus().name(),
                        r.batteryPct() + "%",
                        r.assistanceState() != null ? r.assistanceState().name() : "-"
                ));
            }
            lines.addAll(TerminalUi.table(
                    List.of("NAME", "STATUS", "BATTERY", "ASSIST"),
                    rows,
                    new int[]{14, 16, 10, 20}
            ));
        }
        lines.add("");
        lines.add("Request QrX16 assist: POST /robots/QrX16/assist");
        return ok(TerminalUi.box("ROBOTICS FLEET", lines));
    }

    @PostMapping("/robots/QrX16/assist")
    public ResponseEntity<String> assistQrx16() {
        RobotStatusDto updated = robotService.requestQrx16Assistance();
        auditLogService.log("TERMINAL_ROBOT_ASSIST", "ROBOT", "QrX16", "Source: TERMINAL");
        return ok(TerminalUi.box("QRX16 ASSISTANCE", List.of(
                TerminalUi.GREEN + "QrX16 assistance triggered." + TerminalUi.RESET,
                TerminalUi.kv("Robot", TerminalUi.sanitize(updated.robotName())),
                TerminalUi.kv("Status", updated.operationalStatus().name()),
                TerminalUi.kv("Assist State", updated.assistanceState().name())
        )));
    }

    // -------------------------------------------------------------------------
    // OUTINGS, HEALTH, VIGILANCE, EMERGENCIES, WEATHER, LOCATIONS, ASSISTANCE
    // -------------------------------------------------------------------------

    @GetMapping("/outings")
    public ResponseEntity<String> listOutings() {
        List<OutingDto> outings = outingService.listOutings();
        List<String> lines = new ArrayList<>();
        if (outings.isEmpty()) {
            lines.add("No outings scheduled.");
        } else {
            for (OutingDto o : outings.stream().limit(10).toList()) {
                lines.add(o.id().toString().substring(0, 8) + " | " + o.status().name()
                        + " | " + TerminalUi.sanitize(o.title()) + " (" + o.durationHours() + "h)");
            }
        }
        lines.add("");
        lines.add("POST /outings?title=...&durationHours=2&difficulty=MEDIUM");
        return ok(TerminalUi.box("EXPEDITION OUTINGS", lines));
    }

    @PostMapping("/outings")
    public ResponseEntity<String> createOuting(
            @RequestParam(required = false) String title,
            @RequestParam(defaultValue = "2") int durationHours,
            @RequestParam(defaultValue = "MEDIUM") String difficulty) {
        if (title == null || title.isBlank()) {
            return errorBox(HttpStatus.BAD_REQUEST, "CREATE OUTING", "'title' is required.");
        }
        OutingDifficulty diff;
        try {
            diff = OutingDifficulty.valueOf(difficulty.toUpperCase());
        } catch (IllegalArgumentException e) {
            return errorBox(HttpStatus.BAD_REQUEST, "CREATE OUTING", "Invalid difficulty: EASY, MEDIUM, HARD.");
        }
        OutingDto created = outingService.saveOuting(new CreateOutingRequest(
                null, EntitySource.WEB, title, durationHours, diff,
                OutingMode.ON_FOOT, 35.0, OutingStatus.PLANNED, List.of(), true, List.of()));
        auditLogService.log("TERMINAL_OUTING_CREATE", "OUTING", created.id().toString(), "Source: TERMINAL");
        return ok(TerminalUi.box("OUTING CREATED", List.of(
                TerminalUi.GREEN + "Outing planned." + TerminalUi.RESET,
                TerminalUi.kv("ID", created.id().toString()),
                TerminalUi.kv("Title", TerminalUi.sanitize(created.title())),
                TerminalUi.kv("Duration", created.durationHours() + " h")
        )));
    }

    @PostMapping("/outings/{id}/start")
    public ResponseEntity<String> startOuting(@PathVariable String id) {
        UUID uuid = parseUuid(id);
        if (uuid == null) {
            return errorBox(HttpStatus.BAD_REQUEST, "INVALID ID", "Invalid outing UUID: " + id);
        }
        OutingDto started = outingService.startOuting(uuid);
        auditLogService.log("TERMINAL_OUTING_START", "OUTING", uuid.toString(), "Source: TERMINAL");
        return ok(TerminalUi.box("OUTING STARTED", List.of(
                TerminalUi.GREEN + "Outing is now IN PROGRESS." + TerminalUi.RESET,
                TerminalUi.kv("ID", started.id().toString()),
                TerminalUi.kv("Status", started.status().name())
        )));
    }

    @GetMapping("/health")
    public ResponseEntity<String> listHealth() {
        List<HealthMeasurementDto> list = healthService.listMeasurements();
        List<String> lines = new ArrayList<>();
        if (list.isEmpty()) {
            lines.add("No health measurements recorded.");
        } else {
            for (HealthMeasurementDto h : list.stream().limit(10).toList()) {
                lines.add(String.format("HR: %d bpm | Temp: %.1fC | Fatigue: %d/5",
                        h.heartRateBpm(), h.bodyTempC(), h.fatigueLevel()));
            }
        }
        lines.add("");
        lines.add("POST /health?heartRate=78&hydrationPct=82&bodyTempC=36.8");
        return ok(TerminalUi.box("HEALTH MEASUREMENTS", lines));
    }

    @PostMapping("/health")
    public ResponseEntity<String> addHealth(
            @RequestParam int heartRate,
            @RequestParam(defaultValue = "2") int fatigueLevel,
            @RequestParam double bodyTempC) {
        HealthMeasurementDto saved = healthService.addMeasurement(
                new CreateHealthMeasurementRequest(null, EntitySource.WEB, heartRate, bodyTempC,
                        ActivityLevel.MODERATE, 50, fatigueLevel, List.of(), null, Instant.now()));
        auditLogService.log("TERMINAL_HEALTH_ADD", "HEALTH", saved.id().toString(), "Source: TERMINAL");
        return ok(TerminalUi.box("HEALTH RECORDED", List.of(
                TerminalUi.GREEN + "Health measurement saved." + TerminalUi.RESET,
                TerminalUi.kv("Heart Rate", saved.heartRateBpm() + " bpm"),
                TerminalUi.kv("Fatigue", saved.fatigueLevel() + "/5"),
                TerminalUi.kv("Body Temp", saved.bodyTempC() + " C")
        )));
    }

    @GetMapping("/vigilance")
    public ResponseEntity<String> listVigilance() {
        List<VigilanceScoreDto> scores = vigilanceService.listScores(5);
        List<String> lines = new ArrayList<>();
        if (scores.isEmpty()) {
            lines.add("No vigilance scores recorded.");
        } else {
            for (VigilanceScoreDto v : scores) {
                lines.add("Score: " + v.score() + "/100 | " + v.timestamp());
            }
        }
        return ok(TerminalUi.box("VIGILANCE SCORES", lines));
    }

    @GetMapping("/emergencies")
    public ResponseEntity<String> listEmergencies() {
        List<EmergencyEventDto> sosList = emergencyService.listSos();
        List<String> lines = new ArrayList<>();
        if (sosList.isEmpty()) {
            lines.add("No SOS events recorded.");
        } else {
            for (EmergencyEventDto e : sosList.stream().limit(10).toList()) {
                lines.add(e.id().toString().substring(0, 8) + " | " + e.sosState().name()
                        + " | " + TerminalUi.sanitize(e.reason()));
            }
        }
        lines.add("");
        lines.add("POST /emergencies?reason=... | PATCH /emergencies/{id}/acknowledge");
        return ok(TerminalUi.box("SOS EMERGENCIES", lines));
    }

    @PostMapping("/emergencies")
    public ResponseEntity<String> triggerSos(
            @RequestParam(defaultValue = "Terminal SOS") String reason,
            @RequestParam(required = false) String notes) {
        EmergencyEventDto created = emergencyService.activateSos(
                new ActivateSosRequest(null, EntitySource.WEB, reason, -24.7, 15.3, Instant.now()));
        auditLogService.log("TERMINAL_SOS_TRIGGER", "SOS", created.id().toString(), "Source: TERMINAL");
        return ok(TerminalUi.box("SOS ACTIVATED", List.of(
                TerminalUi.RED + TerminalUi.BOLD + "SOS EMERGENCY ACTIVATED" + TerminalUi.RESET,
                TerminalUi.kv("ID", created.id().toString()),
                TerminalUi.kv("Reason", TerminalUi.sanitize(created.reason()))
        )));
    }

    @PatchMapping("/emergencies/{id}/acknowledge")
    public ResponseEntity<String> acknowledgeSos(@PathVariable String id,
                                                 @AuthenticationPrincipal UserPrincipal principal) {
        UUID uuid = parseUuid(id);
        if (uuid == null) {
            return errorBox(HttpStatus.BAD_REQUEST, "INVALID ID", "Invalid SOS UUID: " + id);
        }
        String actor = principal != null ? principal.getEmail() : "terminal";
        EmergencyEventDto updated = emergencyService.acknowledgeSos(uuid, actor);
        auditLogService.log("TERMINAL_SOS_ACK", "SOS", uuid.toString(), "Source: TERMINAL");
        return ok(TerminalUi.box("SOS ACKNOWLEDGED", List.of(
                TerminalUi.GREEN + "SOS event acknowledged." + TerminalUi.RESET,
                TerminalUi.kv("ID", updated.id().toString()),
                TerminalUi.kv("Status", updated.sosState().name())
        )));
    }

    @GetMapping("/weather")
    public ResponseEntity<String> weather() {
        WeatherSnapshotDto w = weatherService.getCurrentWeather();
        return ok(TerminalUi.box("NAMIB WEATHER", List.of(
                TerminalUi.kv("Origin", w.origin().name()),
                TerminalUi.kv("Temperature", String.format("%.1f C", w.currentTempC())),
                TerminalUi.kv("Humidity", String.format("%.1f %%", w.humidityPct())),
                TerminalUi.kv("Wind Speed", String.format("%.1f km/h", w.windKmh())),
                TerminalUi.kv("Heat Risk", w.heatRiskLevel().name())
        )));
    }

    @GetMapping("/locations")
    public ResponseEntity<String> locations() {
        List<GeoPositionDto> positions = locationService.getLatestPositions();
        List<String> lines = new ArrayList<>();
        if (positions.isEmpty()) {
            lines.add("No GPS positions recorded.");
        } else {
            for (GeoPositionDto p : positions.stream().limit(10).toList()) {
                lines.add(TerminalUi.padRight(TerminalUi.sanitize(p.label()), 22)
                        + String.format(" (%.4f, %.4f)", p.latitude(), p.longitude()));
            }
        }
        return ok(TerminalUi.box("GPS LOCATIONS", lines));
    }

    @GetMapping("/assistance")
    public ResponseEntity<String> listAssistance() {
        List<AssistanceMessageDto> msgs = assistanceService.listMessages();
        List<String> lines = new ArrayList<>();
        if (msgs.isEmpty()) {
            lines.add("No assistance messages.");
        } else {
            for (AssistanceMessageDto m : msgs.stream().limit(10).toList()) {
                lines.add("[" + TerminalUi.sanitize(m.senderName()) + "] " + TerminalUi.sanitize(m.content()));
            }
        }
        lines.add("");
        lines.add("Send: POST /assistance?content=...");
        return ok(TerminalUi.box("ASSISTANCE MESSAGES", lines));
    }

    @PostMapping("/assistance")
    public ResponseEntity<String> sendAssistance(@RequestParam(required = false) String content,
                                                 @AuthenticationPrincipal UserPrincipal principal) {
        if (content == null || content.isBlank()) {
            return errorBox(HttpStatus.BAD_REQUEST, "ASSISTANCE", "'content' is required.");
        }
        String sender = principal != null ? principal.getEmail() : "terminal";
        AssistanceMessageDto saved = assistanceService.sendMessage(
                new SendMessageRequest(null, EntitySource.WEB, content, SenderRole.EXPLORER), sender);
        auditLogService.log("TERMINAL_ASSISTANCE_SEND", "ASSISTANCE", saved.id().toString(), "Source: TERMINAL");
        return ok(TerminalUi.box("MESSAGE SENT", List.of(
                TerminalUi.GREEN + "Assistance message sent." + TerminalUi.RESET,
                TerminalUi.kv("ID", saved.id().toString()),
                TerminalUi.kv("Content", TerminalUi.sanitize(saved.content()))
        )));
    }

    private UUID parseUuid(String raw) {
        try {
            return UUID.fromString(raw);
        } catch (IllegalArgumentException ex) {
            return null;
        }
    }
}
