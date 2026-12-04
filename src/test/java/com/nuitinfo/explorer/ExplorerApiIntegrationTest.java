package com.nuitinfo.explorer;

import static org.hamcrest.Matchers.greaterThan;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ExplorerApiIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    private String loginAndGetToken(String email, String password) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email": "%s", "password": "%s"}
                                """.formatted(email, password)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andReturn();
        JsonNode json = objectMapper.readTree(result.getResponse().getContentAsString());
        return json.get("token").asText();
    }

    @Test
    void unauthenticatedRequestReturns401() throws Exception {
        mockMvc.perform(get("/api/expedition/current"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void roleMatrixEnforcesHealthWriteAndSosAcknowledge() throws Exception {
        String explorerToken = loginAndGetToken("explorer@namib.org", "demo");
        String operatorToken = loginAndGetToken("operator@namib.org", "demo");

        // REMOTE_OPERATOR cannot create health measurement (403)
        mockMvc.perform(post("/api/health/measurements")
                        .header("Authorization", "Bearer " + operatorToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"heartRateBpm": 85, "activityLevel": "MODERATE", "fatigueLevel": 3}
                                """))
                .andExpect(status().isForbidden());

        // EXPLORER can trigger SOS
        MvcResult sosResult = mockMvc.perform(post("/api/emergencies/sos")
                        .header("Authorization", "Bearer " + explorerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"reason": "Chute secteur dune nord", "latitude": -24.71, "longitude": 15.31}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.sosState").value("TRANSMITTED"))
                .andReturn();

        String sosId = objectMapper.readTree(sosResult.getResponse().getContentAsString()).get("id").asText();

        // EXPLORER cannot acknowledge SOS (403)
        mockMvc.perform(patch("/api/emergencies/sos/" + sosId + "/acknowledge")
                        .header("Authorization", "Bearer " + explorerToken))
                .andExpect(status().isForbidden());

        // REMOTE_OPERATOR can acknowledge SOS
        mockMvc.perform(patch("/api/emergencies/sos/" + sosId + "/acknowledge")
                        .header("Authorization", "Bearer " + operatorToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sosState").value("ACKNOWLEDGED"));
    }

    @Test
    void outingBlockedAbove45DegreesAndSyncIsIdempotent() throws Exception {
        String explorerToken = loginAndGetToken("explorer@namib.org", "demo");

        MvcResult outingResult = mockMvc.perform(post("/api/outings")
                        .header("Authorization", "Bearer " + explorerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "Reconnaissance crête est",
                                  "durationHours": 4,
                                  "difficulty": "MODERATE",
                                  "mode": "ON_FOOT",
                                  "expectedTempC": 46.0
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.blockingIssues", hasSize(greaterThan(0))))
                .andReturn();

        String outingId = objectMapper.readTree(outingResult.getResponse().getContentAsString()).get("id").asText();

        mockMvc.perform(post("/api/outings/" + outingId + "/start")
                        .header("Authorization", "Bearer " + explorerToken))
                .andExpect(status().isConflict());

        // Offline sync idempotency check
        String syncBody = """
                {
                  "items": [
                    {
                      "id": "sync-test-item-1",
                      "entityType": "MESSAGE",
                      "entityId": "11111111-1111-1111-1111-111111111111",
                      "action": "CREATE",
                      "payload": {
                        "id": "11111111-1111-1111-1111-111111111111",
                        "content": "Message hors ligne synchronisé",
                        "senderRole": "EXPLORER"
                      },
                      "createdAt": "2026-12-03T19:00:00Z"
                    }
                  ]
                }
                """;

        mockMvc.perform(post("/api/sync")
                        .header("Authorization", "Bearer " + explorerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(syncBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.syncedIds[0]").value("sync-test-item-1"));

        // Second call with same queueItemId remains idempotent
        mockMvc.perform(post("/api/sync")
                        .header("Authorization", "Bearer " + explorerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(syncBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.results[0].status").value("SYNCED"));

        // Weather endpoint returns enriched forecast fields
        mockMvc.perform(get("/api/weather/current")
                        .header("Authorization", "Bearer " + explorerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.hourlyForecast24h[0].humidityPct").isNumber())
                .andExpect(jsonPath("$.hourlyForecast24h[0].uvIndex").isNumber())
                .andExpect(jsonPath("$.hourlyForecast24h[0].weatherCode").isNumber())
                .andExpect(jsonPath("$.hourlyForecast24h[0].precipitationProbPct").isNumber());
    }

    @Test
    void registerCreatesExplorerIgnoresRoleHandlesDuplicatesAndValidates() throws Exception {
        // 1. Inscription OK + tentative role=ADMIN ignorée -> reste EXPLORER
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "New.Explorer@Namib.org",
                                  "password": "StrongPassword123",
                                  "displayName": "Nadia Khelifi",
                                  "role": "ADMIN"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.user.email").value("new.explorer@namib.org"))
                .andExpect(jsonPath("$.user.name").value("Nadia Khelifi"))
                .andExpect(jsonPath("$.user.role").value("EXPLORER"));

        // 2. Email dupliqué (insensible à la casse) -> 409 Conflict
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "NEW.EXPLORER@namib.org",
                                  "password": "StrongPassword123",
                                  "displayName": "Autre Nom"
                                }
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));

        // 3. Mot de passe trop court -> 400 ProblemDetail avec errors.password
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "short@namib.org",
                                  "password": "short",
                                  "displayName": "Short Pass"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.password").isNotEmpty());

        // 4. Login possible ensuite avec le compte créé
        loginAndGetToken("new.explorer@namib.org", "StrongPassword123");
    }
}
