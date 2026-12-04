package com.nuitinfo.explorer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.nuitinfo.explorer.domain.entity.AlertEntity;
import com.nuitinfo.explorer.domain.entity.ExpeditionEntity;
import com.nuitinfo.explorer.domain.enums.WeatherDataOrigin;
import com.nuitinfo.explorer.dto.AlertDtos.AlertDto;
import com.nuitinfo.explorer.dto.TelemetryDtos.WeatherForecastPointDto;
import com.nuitinfo.explorer.dto.TelemetryDtos.WeatherSnapshotDto;
import com.nuitinfo.explorer.repository.AlertRepository;
import com.nuitinfo.explorer.repository.ExpeditionRepository;
import com.nuitinfo.explorer.service.AlertRuleEngineService;
import com.nuitinfo.explorer.service.WeatherService;
import java.lang.reflect.Field;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.web.client.RestClient;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class RecetteBackendIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private AlertRuleEngineService ruleEngine;

    @Autowired
    private AlertRepository alertRepository;

    @Autowired
    private ExpeditionRepository expeditionRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private String login(String email, String password) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"%s","password":"%s"}
                                """.formatted(email, password)))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString()).get("token").asText();
    }

    @Test
    void alertRuleEngineFiresAllRulesAndRespects10MinAntiRepeat() {
        ExpeditionEntity exp = expeditionRepository.findFirstByOrderByStartedAtDesc().orElseThrow();
        UUID expId = exp.getId();

        Map<String, Object> hotContext = Map.ofEntries(
                Map.entry("physio.bodyTemp", 39.0),
                Map.entry("camp.temp", 46.0),
                Map.entry("robots.ch2019.snakeDetected", true),
                Map.entry("weather.gust3h", 65.0),
                Map.entry("resources.waterHoursLeft", 4.0),
                Map.entry("robots.qrx16.battery", 15),
                Map.entry("robots.ch2019.battery", 80),
                Map.entry("mobile.vigilanceScore", 32),
                Map.entry("tasks.overdueCount", 2),
                Map.entry("mobile.gpsLostMinutes", 20)
        );

        List<AlertDto> firstRun = ruleEngine.evaluateRules(expId, hotContext);
        assertThat(firstRun).hasSize(8);

        // Immediate re-evaluation within 10 minutes must NOT duplicate any rule alert
        List<AlertDto> secondRun = ruleEngine.evaluateRules(expId, hotContext);
        assertThat(secondRun).isEmpty();

        // Backdate one alert by 11 minutes to simulate window expiration -> only that rule re-triggers
        AlertEntity heatstroke = alertRepository
                .findFirstByExpeditionIdAndRuleIdAndCreatedAtAfterOrderByCreatedAtDesc(
                        expId, "heatstroke", Instant.now().minus(10, ChronoUnit.MINUTES))
                .orElseThrow();
        jdbcTemplate.update(
                "UPDATE alerts SET created_at = ? WHERE id = ?",
                java.sql.Timestamp.from(Instant.now().minus(11, ChronoUnit.MINUTES)),
                heatstroke.getId());

        List<AlertDto> thirdRun = ruleEngine.evaluateRules(expId, hotContext);
        assertThat(thirdRun).extracting(AlertDto::ruleId).containsExactly("heatstroke");
    }

    @Test
    void weatherServiceFallsBackToSimulatedAndCacheStaleWhenOpenMeteoUnreachable() throws Exception {
        WeatherService unreachable = new WeatherService(-24.7, 15.3);
        Field rcField = WeatherService.class.getDeclaredField("restClient");
        rcField.setAccessible(true);
        rcField.set(unreachable, RestClient.builder().baseUrl("http://127.0.0.1:1").build());

        // Initially SIMULATED -> stays SIMULATED on failure
        unreachable.refreshFromOpenMeteo();
        assertThat(unreachable.getCurrentWeather().origin()).isEqualTo(WeatherDataOrigin.SIMULATED);

        // If previously LIVE_API -> degrades to CACHE_STALE preserving last forecast
        Field snapField = WeatherService.class.getDeclaredField("latestSnapshot");
        snapField.setAccessible(true);
        WeatherSnapshotDto live = new WeatherSnapshotDto(
                -24.7, 15.3, WeatherDataOrigin.LIVE_API, Instant.now(),
                35.0, 20.0, 12.0, 22.0, 7.0, false, 37.0,
                com.nuitinfo.explorer.domain.enums.StatusLevel.OK,
                List.of(new WeatherForecastPointDto("T+1h", 35.0, 12.0, 22.0, 20.0, 7.0, 0, 0.0)),
                List.of()
        );
        snapField.set(unreachable, live);

        unreachable.refreshFromOpenMeteo();
        assertThat(unreachable.getCurrentWeather().origin()).isEqualTo(WeatherDataOrigin.CACHE_STALE);
        assertThat(unreachable.getCurrentWeather().currentTempC()).isEqualTo(35.0);
    }

    @Test
    void fullRoleMatrixAndCorsAndBoundaryRulesAreEnforced() throws Exception {
        String explorer = login("explorer@namib.org", "demo");
        String operator = login("operator@namib.org", "demo");
        String admin = login("admin@namib.org", "demo");

        // Auth failure identical message
        MvcResult badPass = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"explorer@namib.org\",\"password\":\"wrong\"}"))
                .andExpect(status().isUnauthorized())
                .andReturn();
        MvcResult badEmail = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"nobody@namib.org\",\"password\":\"demo\"}"))
                .andExpect(status().isUnauthorized())
                .andReturn();
        assertThat(objectMapper.readTree(badPass.getResponse().getContentAsString()).get("detail").asText())
                .isEqualTo(objectMapper.readTree(badEmail.getResponse().getContentAsString()).get("detail").asText());

        // REMOTE_OPERATOR write restrictions -> 403
        mockMvc.perform(post("/api/outings")
                        .header("Authorization", "Bearer " + operator)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Op\",\"durationHours\":2,\"difficulty\":\"EASY\",\"mode\":\"ON_FOOT\",\"expectedTempC\":35}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/emergencies/sos")
                        .header("Authorization", "Bearer " + operator)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reason\":\"Op\",\"latitude\":-24.7,\"longitude\":15.3}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/robots/QrX16/assist")
                        .header("Authorization", "Bearer " + operator))
                .andExpect(status().isForbidden());

        // Outing 44.9 allowed vs 45.0 blocked
        MvcResult okOut = mockMvc.perform(post("/api/outings")
                        .header("Authorization", "Bearer " + explorer)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Limit 44.9\",\"durationHours\":2,\"difficulty\":\"EASY\",\"mode\":\"ON_FOOT\",\"expectedTempC\":44.9}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.blockingIssues", hasSize(0)))
                .andReturn();
        String okOutId = objectMapper.readTree(okOut.getResponse().getContentAsString()).get("id").asText();
        mockMvc.perform(post("/api/outings/" + okOutId + "/start")
                        .header("Authorization", "Bearer " + explorer))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("IN_PROGRESS"));

        MvcResult blockedOut = mockMvc.perform(post("/api/outings")
                        .header("Authorization", "Bearer " + admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Limit 45.0\",\"durationHours\":2,\"difficulty\":\"EASY\",\"mode\":\"ON_FOOT\",\"expectedTempC\":45.0}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.blockingIssues", hasSize(1)))
                .andReturn();
        String blockedOutId = objectMapper.readTree(blockedOut.getResponse().getContentAsString()).get("id").asText();
        mockMvc.perform(post("/api/outings/" + blockedOutId + "/start")
                        .header("Authorization", "Bearer " + admin))
                .andExpect(status().isConflict());

        // Task lifecycle + DELETE
        MvcResult taskRes = mockMvc.perform(post("/api/tasks")
                        .header("Authorization", "Bearer " + explorer)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Checklist Recette\",\"category\":\"CAMP\",\"recurrence\":\"ONCE\",\"dueAt\":\"2020-01-01T00:00:00Z\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("EN_RETARD"))
                .andReturn();
        String taskId = objectMapper.readTree(taskRes.getResponse().getContentAsString()).get("id").asText();
        mockMvc.perform(delete("/api/tasks/" + taskId)
                        .header("Authorization", "Bearer " + explorer))
                .andExpect(status().isNoContent());

        // CORS allowed origin
        mockMvc.perform(options("/api/expedition/current")
                        .header("Origin", "http://localhost:4200")
                        .header("Access-Control-Request-Method", "GET"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:4200"));
    }

    @Test
    void lot1RegressionTestsSyncPartialBypass45MalformedJson405AndConcurrentRegister() throws Exception {
        String explorer = login("explorer@namib.org", "demo");

        // 1. Outing bypass attempt with status=IN_PROGRESS and expectedTempC=46 -> forced to PLANNED, /start -> 409
        MvcResult bypassRes = mockMvc.perform(post("/api/outings")
                        .header("Authorization", "Bearer " + explorer)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "Bypass 45",
                                  "durationHours": 2,
                                  "difficulty": "EASY",
                                  "mode": "ON_FOOT",
                                  "expectedTempC": 46.0,
                                  "status": "IN_PROGRESS"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PLANNED"))
                .andReturn();
        String bypassId = objectMapper.readTree(bypassRes.getResponse().getContentAsString()).get("id").asText();
        mockMvc.perform(post("/api/outings/" + bypassId + "/start")
                        .header("Authorization", "Bearer " + explorer))
                .andExpect(status().isConflict());

        // 2. Malformed JSON -> 400 ProblemDetail (not 401)
        mockMvc.perform(post("/api/outings")
                        .header("Authorization", "Bearer " + explorer)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{bad json"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        // 3. 405 Method Not Allowed -> 405 ProblemDetail (not 401)
        mockMvc.perform(delete("/api/expedition/current")
                        .header("Authorization", "Bearer " + explorer))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(jsonPath("$.status").value(405));

        // 4. Partial sync conflict: item 1 CONSUME > stock -> CONFLICT, item 2 HEALTH_REPORT -> SYNCED, overall 200
        MvcResult resourcesRes = mockMvc.perform(get("/api/resources")
                        .header("Authorization", "Bearer " + explorer))
                .andExpect(status().isOk())
                .andReturn();
        String resourceId = objectMapper.readTree(resourcesRes.getResponse().getContentAsString())
                .get(0).get("id").asText();
        String syncBody = """
                {
                  "items": [
                    {
                      "id": "sync-partial-bad",
                      "entityType": "RESOURCE",
                      "entityId": "%s",
                      "action": "CONSUME",
                      "payload": { "delta": 999999.0 },
                      "createdAt": "2026-12-03T19:00:00Z"
                    },
                    {
                      "id": "sync-partial-good",
                      "entityType": "HEALTH_REPORT",
                      "entityId": "%s",
                      "action": "CREATE",
                      "payload": { "heartRateBpm": 82, "activityLevel": "REST", "fatigueLevel": 2 },
                      "createdAt": "2026-12-03T19:01:00Z"
                    }
                  ]
                }
                """.formatted(resourceId, UUID.randomUUID());
        mockMvc.perform(post("/api/sync")
                        .header("Authorization", "Bearer " + explorer)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(syncBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.results[0].status").value("CONFLICT"))
                .andExpect(jsonPath("$.results[1].status").value("SYNCED"))
                .andExpect(jsonPath("$.syncedIds", hasSize(1)));

        // 5. Concurrent duplicate register -> one 201, one 409 (never 401/500)
        String concurrentEmail = "concurrent." + UUID.randomUUID() + "@namib.org";
        String regPayload = """
                {"email": "%s", "password": "Password123!", "displayName": "Concurrent QA"}
                """.formatted(concurrentEmail);
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch go = new CountDownLatch(1);
        ExecutorService pool = Executors.newFixedThreadPool(2);
        Callable<Integer> task = () -> {
            ready.countDown();
            go.await();
            return mockMvc.perform(post("/api/auth/register")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(regPayload))
                    .andReturn()
                    .getResponse()
                    .getStatus();
        };
        Future<Integer> f1 = pool.submit(task);
        Future<Integer> f2 = pool.submit(task);
        ready.await();
        go.countDown();
        List<Integer> statuses = List.of(f1.get(), f2.get());
        pool.shutdown();
        assertThat(statuses).containsExactlyInAnyOrder(201, 409);
    }
}
