package com.smas.backend.dto;

import com.smas.backend.model.Metric;
import java.time.Instant;

/**
 * API representation of a persisted metric snapshot.
 */
public record MetricResponse(
        Long id,
        Long serverId,
        Double cpuUsage,
        Double memoryUsage,
        Double diskUsage,
        Double networkLatency,
        Long uptimeSeconds,
        Instant recordedAt) {

    public static MetricResponse from(Metric metric) {
        return new MetricResponse(
                metric.getId(),
                metric.getServerId(),
                metric.getCpuUsage(),
                metric.getMemoryUsage(),
                metric.getDiskUsage(),
                metric.getNetworkLatency(),
                metric.getUptimeSeconds(),
                metric.getRecordedAt());
    }
}
