package com.smas.agent;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.smas.agent.collector.SystemMetricsCollector;
import com.smas.agent.model.MetricSnapshot;
import org.junit.jupiter.api.Test;

class AgentApplicationTest {

    @Test
    void statusMessageIsAvailable() {
        assertEquals("SMAS Monitoring Agent Ready", AgentApplication.getStatusMessage());
    }

    @Test
    void collectorCollectsValidSystemMetrics() throws InterruptedException {
        SystemMetricsCollector collector = new SystemMetricsCollector("TEST-NODE", "127.0.0.1", 0, 500);
        Thread.sleep(300L);

        MetricSnapshot snapshot = collector.collect();

        assertEquals("TEST-NODE", snapshot.serverName());
        assertNotNull(snapshot.hostname());
        assertFalse(snapshot.hostname().isBlank());
        assertNotNull(snapshot.operatingSystem());
        assertFalse(snapshot.operatingSystem().isBlank());
        assertTrue(snapshot.cpuUsage() >= 0.0 && snapshot.cpuUsage() <= 100.0);
        assertTrue(snapshot.memoryTotalBytes() > 0L);
        assertTrue(snapshot.memoryUsage() >= 0.0 && snapshot.memoryUsage() <= 100.0);
        assertTrue(snapshot.diskTotalBytes() > 0L);
        assertTrue(snapshot.diskUsage() >= 0.0 && snapshot.diskUsage() <= 100.0);
        assertTrue(snapshot.uptimeSeconds() >= 0L);
        assertTrue(snapshot.toJson().contains("\"cpuUsage\":"));
    }
}
