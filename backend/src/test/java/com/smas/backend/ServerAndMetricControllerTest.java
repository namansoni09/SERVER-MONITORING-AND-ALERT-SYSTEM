package com.smas.backend;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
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
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@TestPropertySource(properties = "smas.agent.api-key=test-secret-key")
class ServerAndMetricControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void rejectsMissingOrInvalidApiKeyOnAgentEndpoints() throws Exception {
        String registerBody = """
                {
                  "serverName": "SERVER-AUTH-TEST",
                  "hostname": "auth-host",
                  "ipAddress": "10.0.0.5"
                }
                """;

        mockMvc.perform(post("/api/servers/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registerBody))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(post("/api/metrics")
                        .header("X-API-Key", "wrong-key")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void registersServerIngestsMetricsAndServesDashboardQueries() throws Exception {
        String registerBody = """
                {
                  "serverName": "SERVER-API-TEST",
                  "hostname": "api-test.local",
                  "ipAddress": "192.168.1.50"
                }
                """;

        MvcResult regResult = mockMvc.perform(post("/api/servers/register")
                        .header("X-API-Key", "test-secret-key")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registerBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("SERVER-API-TEST"))
                .andExpect(jsonPath("$.status").value("ONLINE"))
                .andReturn();

        JsonNode regJson = objectMapper.readTree(regResult.getResponse().getContentAsString());
        long serverId = regJson.get("id").asLong();

        String metricBody = """
                {
                  "serverName": "SERVER-API-TEST",
                  "hostname": "api-test.local",
                  "ipAddress": "192.168.1.50",
                  "cpuUsage": 42.5,
                  "memoryUsage": 61.2,
                  "diskUsage": 55.0,
                  "networkLatency": 18.4,
                  "uptimeSeconds": 3600
                }
                """;

        mockMvc.perform(post("/api/metrics")
                        .header("X-API-Key", "test-secret-key")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(metricBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.serverId").value(serverId))
                .andExpect(jsonPath("$.cpuUsage").value(42.5));

        mockMvc.perform(get("/api/servers"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.name == 'SERVER-API-TEST')].latestMetric.cpuUsage").value(42.5));

        mockMvc.perform(get("/api/servers/{id}", serverId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(serverId))
                .andExpect(jsonPath("$.latestMetric.memoryUsage").value(61.2));

        mockMvc.perform(get("/api/servers/{id}/metrics", serverId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].diskUsage").value(55.0));

        mockMvc.perform(get("/api/servers/999999"))
                .andExpect(status().isNotFound());
    }
}
