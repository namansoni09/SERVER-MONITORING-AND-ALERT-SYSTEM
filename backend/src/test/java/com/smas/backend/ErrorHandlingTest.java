package com.smas.backend;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ErrorHandlingTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void returnsBadRequestForInvalidMetricValuesAndMalformedJson() throws Exception {
        String invalidMetrics = """
                {
                  "serverName": "",
                  "cpuUsage": 150.0,
                  "memoryUsage": -5.0,
                  "diskUsage": 50.0,
                  "uptimeSeconds": -1
                }
                """;

        mockMvc.perform(post("/api/metrics")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidMetrics))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Validation failed"))
                .andExpect(jsonPath("$.details.serverName").exists())
                .andExpect(jsonPath("$.details.cpuUsage").exists())
                .andExpect(jsonPath("$.details.memoryUsage").exists())
                .andExpect(jsonPath("$.details.uptimeSeconds").exists());

        mockMvc.perform(post("/api/metrics")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{not-valid-json"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Invalid request payload or parameter"));
    }

    @Test
    void returnsNotFoundForMissingServerAndInvalidAlertFilter() throws Exception {
        mockMvc.perform(get("/api/servers/987654"))
                .andExpect(status().isNotFound());

        mockMvc.perform(get("/api/servers/987654/metrics"))
                .andExpect(status().isNotFound());

        mockMvc.perform(get("/api/alerts").param("status", "UNKNOWN_STATUS"))
                .andExpect(status().isBadRequest());
    }
}
