package com.nuitinfo.explorer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.nuitinfo.explorer.terminal.TerminalUi;
import java.util.regex.Pattern;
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
@ActiveProfiles("dev")
class TerminalModeIntegrationTest {

    private static final Pattern ANSI_PATTERN = Pattern.compile("\u001B\\[[;\\d]*m");

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    private String obtainJwt() throws Exception {
        String email = "terminal.test." + System.nanoTime() + "@namib.org";
        String body = """
                {"email":"%s","password":"TerminalPassword123!","displayName":"Terminal Tester"}
                """.formatted(email);
        MvcResult result = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andReturn();
        JsonNode json = objectMapper.readTree(result.getResponse().getContentAsString());
        return json.get("token").asText();
    }

    private void assert80ColumnsAndNoHtml(String text) {
        assertThat(text).doesNotContain("<html", "<!DOCTYPE", "<body", "<div");
        for (String line : text.split("\n")) {
            String plain = ANSI_PATTERN.matcher(line).replaceAll("");
            assertThat(plain.length())
                    .as("Line exceeds 80 columns: %s", plain)
                    .isLessThanOrEqualTo(TerminalUi.MAX_WIDTH);
        }
    }

    @Test
    void homeScreenDetectsCurlAndReturnsTextPlainWithin80Columns() throws Exception {
        MvcResult res = mockMvc.perform(get("/")
                        .header("User-Agent", "curl/8.5.0")
                        .header("Accept", "*/*"))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", "text/plain;charset=utf-8"))
                .andReturn();

        assertThat(res.getResponse().getHeaders("Vary")).contains("Accept, User-Agent");

        String content = res.getResponse().getContentAsString();
        assertThat(content).contains("EXPLORER ASSISTANT - NAMIB (TERMINAL)");
        assertThat(content).contains("ONLINE");
        assert80ColumnsAndNoHtml(content);
    }

    @Test
    void homeScreenDetectsBrowserAndReturnsHtml() throws Exception {
        MvcResult res = mockMvc.perform(get("/")
                        .header("User-Agent", "Mozilla/5.0")
                        .header("Accept", "text/html"))
                .andExpect(status().isOk())
                .andReturn();

        assertThat(res.getResponse().getContentType()).contains("text/html");
        assertThat(res.getResponse().getContentAsString()).contains("<!DOCTYPE html>");
    }

    @Test
    void formatOverrideWorks() throws Exception {
        mockMvc.perform(get("/?format=terminal")
                        .header("User-Agent", "Mozilla/5.0")
                        .header("Accept", "text/html"))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", "text/plain;charset=utf-8"));

        MvcResult htmlRes = mockMvc.perform(get("/?format=html")
                        .header("User-Agent", "curl/8.5.0"))
                .andExpect(status().isOk())
                .andReturn();
        assertThat(htmlRes.getResponse().getContentType()).contains("text/html");
    }

    @Test
    void helpScreenIsPublicAndWithin80Columns() throws Exception {
        MvcResult res = mockMvc.perform(get("/help").header("User-Agent", "curl/8.5.0"))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", "text/plain;charset=utf-8"))
                .andReturn();

        String content = res.getResponse().getContentAsString();
        assertThat(content).contains("TERMINAL MODE - HELP REFERENCE");
        assertThat(content).contains("/dashboard");
        assert80ColumnsAndNoHtml(content);
    }

    @Test
    void protectedRoutesRequireAuthentication() throws Exception {
        mockMvc.perform(get("/dashboard").header("User-Agent", "curl/8.5.0"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void dashboardAndFeatureRoutesWorkWithJwt() throws Exception {
        String token = obtainJwt();
        String[] routes = {"/dashboard", "/alerts", "/tasks", "/resources", "/robots",
                "/outings", "/health", "/vigilance", "/emergencies", "/weather", "/locations", "/assistance"};

        for (String route : routes) {
            MvcResult res = mockMvc.perform(get(route)
                            .header("User-Agent", "curl/8.5.0")
                            .header("Authorization", "Bearer " + token))
                    .andExpect(status().isOk())
                    .andExpect(header().string("Content-Type", "text/plain;charset=utf-8"))
                    .andReturn();
            assert80ColumnsAndNoHtml(res.getResponse().getContentAsString());
        }
    }

    @Test
    void terminalToWebAndWebToTerminalSynchronization() throws Exception {
        String token = obtainJwt();

        // 1. Create a task via Terminal
        MvcResult createRes = mockMvc.perform(post("/tasks")
                        .header("User-Agent", "curl/8.5.0")
                        .header("Authorization", "Bearer " + token)
                        .param("title", "Check Solar Array")
                        .param("priority", "HIGH")
                        .param("category", "ENERGIE"))
                .andExpect(status().isOk())
                .andReturn();

        String createBody = createRes.getResponse().getContentAsString();
        assertThat(createBody).contains("TASK CREATED");
        assertThat(createBody).contains("Check Solar Array");

        // 2. Verify it appears in the Web JSON API (/api/tasks)
        MvcResult webTasks = mockMvc.perform(get("/api/tasks")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn();
        assertThat(webTasks.getResponse().getContentAsString()).contains("Check Solar Array");

        // 3. Extract ID from JSON and complete it via Terminal
        JsonNode tasksJson = objectMapper.readTree(webTasks.getResponse().getContentAsString());
        String taskId = null;
        for (JsonNode node : tasksJson) {
            if ("Check Solar Array".equals(node.get("title").asText())) {
                taskId = node.get("id").asText();
                break;
            }
        }
        assertThat(taskId).isNotNull();

        mockMvc.perform(patch("/tasks/" + taskId + "/complete")
                        .header("User-Agent", "curl/8.5.0")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());

        // 4. Delete it via Terminal
        mockMvc.perform(delete("/tasks/" + taskId)
                        .header("User-Agent", "curl/8.5.0")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());
    }

    @Test
    void validationAndErrorHandlingReturnMeaningfulTerminalErrors() throws Exception {
        String token = obtainJwt();

        MvcResult badTask = mockMvc.perform(post("/tasks")
                        .header("User-Agent", "curl/8.5.0")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isBadRequest())
                .andReturn();
        assertThat(badTask.getResponse().getContentAsString()).contains("ERROR 400");

        MvcResult badUuid = mockMvc.perform(patch("/alerts/not-a-uuid/acknowledge")
                        .header("User-Agent", "curl/8.5.0")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isBadRequest())
                .andReturn();
        assertThat(badUuid.getResponse().getContentAsString()).contains("Invalid alert UUID");
    }
}
