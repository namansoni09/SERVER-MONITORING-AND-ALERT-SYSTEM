package com.smas.backend;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import com.smas.backend.dto.MetricIngestRequest;
import com.smas.backend.model.Alert;
import com.smas.backend.model.AlertSeverity;
import com.smas.backend.model.AlertStatus;
import com.smas.backend.model.MetricType;
import com.smas.backend.model.Server;
import com.smas.backend.model.ServerStatus;
import com.smas.backend.repository.AlertRepository;
import com.smas.backend.repository.ServerRepository;
import com.smas.backend.service.HeartbeatMonitorService;
import com.smas.backend.service.ServerService;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;

@SpringBootTest
@ActiveProfiles("test")
@TestPropertySource(properties = {
        "smas.scheduling.enabled=false",
        "smas.alerts.offline-timeout-seconds=30"
})
class HeartbeatMonitorServiceTest {

    @Autowired
    private ServerRepository serverRepository;

    @Autowired
    private AlertRepository alertRepository;

    @Autowired
    private HeartbeatMonitorService heartbeatMonitorService;

    @Autowired
    private ServerService serverService;

    @Test
    void marksStaleServerOfflineWithCriticalAlertAndRecoversOnReconnect() {
        Server server = new Server("HEARTBEAT-SRV", "hb.local", "10.0.0.10");
        server.setStatus(ServerStatus.ONLINE);
        server.setLastSeen(Instant.now().minusSeconds(60));
        Server saved = serverRepository.save(server);

        heartbeatMonitorService.detectOfflineServers();

        Server updated = serverRepository.findById(saved.getId()).orElseThrow();
        assertEquals(ServerStatus.OFFLINE, updated.getStatus());

        Alert offlineAlert = alertRepository
                .findFirstByServer_IdAndMetricTypeAndStatusOrderByCreatedAtDesc(
                        saved.getId(), MetricType.HEARTBEAT, AlertStatus.ACTIVE)
                .orElseThrow();
        assertEquals(AlertSeverity.CRITICAL, offlineAlert.getSeverity());

        // Simulate agent reconnecting and sending normal metrics
        serverService.recordMetric(new MetricIngestRequest(
                "HEARTBEAT-SRV",
                "hb.local",
                "10.0.0.10",
                20.0,
                40.0,
                50.0,
                15.0,
                100L));

        Server reconnected = serverRepository.findById(saved.getId()).orElseThrow();
        assertEquals(ServerStatus.ONLINE, reconnected.getStatus());

        Alert resolvedAlert = alertRepository.findById(offlineAlert.getId()).orElseThrow();
        assertEquals(AlertStatus.RESOLVED, resolvedAlert.getStatus());
        assertNotNull(resolvedAlert.getResolvedAt());
    }
}
