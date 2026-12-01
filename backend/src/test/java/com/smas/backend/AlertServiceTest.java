package com.smas.backend;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.smas.backend.model.Alert;
import com.smas.backend.model.AlertSeverity;
import com.smas.backend.model.AlertStatus;
import com.smas.backend.model.MetricType;
import com.smas.backend.repository.AlertRepository;
import java.util.List;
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
class AlertServiceTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private AlertRepository alertRepository;

    @Test
    void createsUpdatesWithoutDuplicatesAndResolvesAlertsOnNormalMetrics() throws Exception {
        alertRepository.deleteAll();

        // 1. CPU > 80% triggers WARNING alert
        postMetric("ALERT-SRV", 84.0, 40.0, 50.0, 20.0);

        List<Alert> activeAfterFirst = alertRepository.findByStatusWithServerOrderByCreatedAtDesc(AlertStatus.ACTIVE);
        assertEquals(1, activeAfterFirst.size());
        assertEquals(MetricType.CPU, activeAfterFirst.get(0).getMetricType());
        assertEquals(AlertSeverity.WARNING, activeAfterFirst.get(0).getSeverity());

        // 2. Repeated CPU spike >= 92% updates the existing active alert to CRITICAL (no duplicate row)
        postMetric("ALERT-SRV", 95.5, 40.0, 50.0, 20.0);

        List<Alert> activeAfterSecond = alertRepository.findByStatusWithServerOrderByCreatedAtDesc(AlertStatus.ACTIVE);
        assertEquals(1, activeAfterSecond.size());
        assertEquals(AlertSeverity.CRITICAL, activeAfterSecond.get(0).getSeverity());
        assertEquals(95.5, activeAfterSecond.get(0).getCurrentValue());

        // 3. RAM > 85%, Disk > 90%, Latency > 200ms create their own distinct active alerts
        postMetric("ALERT-SRV", 95.5, 88.0, 93.0, 250.0);
        assertEquals(4, alertRepository.countByStatus(AlertStatus.ACTIVE));

        mockMvc.perform(get("/api/dashboard/summary"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.activeAlerts").value(4));

        // 4. Returning all metrics to normal resolves all 4 active alerts
        postMetric("ALERT-SRV", 25.0, 50.0, 60.0, 20.0);

        assertEquals(0, alertRepository.countByStatus(AlertStatus.ACTIVE));
        List<Alert> resolved = alertRepository.findByStatusWithServerOrderByCreatedAtDesc(AlertStatus.RESOLVED);
        assertEquals(4, resolved.size());
        resolved.forEach(a -> assertNotNull(a.getResolvedAt()));

        mockMvc.perform(get("/api/alerts").param("status", "RESOLVED"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(4));
    }

    private void postMetric(String serverName, double cpu, double ram, double disk, double latency) throws Exception {
        String body = """
                {
                  "serverName": "%s",
                  "hostname": "alert-test.local",
                  "ipAddress": "127.0.0.1",
                  "cpuUsage": %s,
                  "memoryUsage": %s,
                  "diskUsage": %s,
                  "networkLatency": %s,
                  "uptimeSeconds": 1000
                }
                """.formatted(serverName, cpu, ram, disk, latency);

        mockMvc.perform(post("/api/metrics")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated());
    }
}
