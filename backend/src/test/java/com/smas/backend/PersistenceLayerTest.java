package com.smas.backend;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.smas.backend.model.Alert;
import com.smas.backend.model.AlertSeverity;
import com.smas.backend.model.AlertStatus;
import com.smas.backend.model.Metric;
import com.smas.backend.model.MetricType;
import com.smas.backend.model.Server;
import com.smas.backend.model.ServerStatus;
import com.smas.backend.repository.AlertRepository;
import com.smas.backend.repository.MetricRepository;
import com.smas.backend.repository.ServerRepository;
import jakarta.persistence.EntityManager;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.ActiveProfiles;

@DataJpaTest
@ActiveProfiles("test")
class PersistenceLayerTest {

    @Autowired
    private ServerRepository serverRepository;

    @Autowired
    private MetricRepository metricRepository;

    @Autowired
    private AlertRepository alertRepository;

    @Autowired
    private EntityManager entityManager;

    @Test
    void savesAndRetrievesServerMetricsAndAlertsWithRelationships() {
        Server server = new Server("SERVER-01", "server-01.local", "127.0.0.1");
        server.setStatus(ServerStatus.ONLINE);
        server.setLastSeen(Instant.now());
        Server savedServer = serverRepository.save(server);

        assertNotNull(savedServer.getId());
        assertNotNull(savedServer.getCreatedAt());
        assertNotNull(savedServer.getUpdatedAt());

        Metric olderMetric = new Metric(savedServer, 35.0, 50.0, 60.0, 12.0, 1000L);
        olderMetric.setRecordedAt(Instant.now().minusSeconds(30));
        Metric newerMetric = new Metric(savedServer, 88.5, 62.0, 61.0, 15.5, 1030L);
        newerMetric.setRecordedAt(Instant.now());
        metricRepository.save(olderMetric);
        metricRepository.save(newerMetric);

        Alert alert = new Alert(
                savedServer,
                MetricType.CPU,
                88.5,
                80.0,
                AlertSeverity.WARNING,
                "CPU usage exceeded threshold");
        Alert savedAlert = alertRepository.save(alert);

        entityManager.flush();
        entityManager.clear();

        Optional<Server> foundServer = serverRepository.findByName("SERVER-01");
        assertTrue(foundServer.isPresent());
        assertEquals("server-01.local", foundServer.get().getHostname());

        Optional<Metric> latestMetric =
                metricRepository.findTopByServer_IdOrderByRecordedAtDesc(savedServer.getId());
        assertTrue(latestMetric.isPresent());
        assertEquals(88.5, latestMetric.get().getCpuUsage());
        assertEquals(savedServer.getId(), latestMetric.get().getServerId());

        List<Metric> history =
                metricRepository.findByServer_IdOrderByRecordedAtDesc(savedServer.getId(), PageRequest.of(0, 10));
        assertEquals(2, history.size());
        assertEquals(88.5, history.get(0).getCpuUsage());

        Optional<Alert> activeAlert =
                alertRepository.findFirstByServer_IdAndMetricTypeAndStatusOrderByCreatedAtDesc(
                        savedServer.getId(), MetricType.CPU, AlertStatus.ACTIVE);
        assertTrue(activeAlert.isPresent());
        assertEquals(savedAlert.getId(), activeAlert.get().getId());
        assertEquals(AlertSeverity.WARNING, activeAlert.get().getSeverity());

        List<Alert> activeAlertsWithServer =
                alertRepository.findByStatusWithServerOrderByCreatedAtDesc(AlertStatus.ACTIVE);
        assertEquals(1, activeAlertsWithServer.size());
        assertEquals("SERVER-01", activeAlertsWithServer.get(0).getServer().getName());
    }
}
