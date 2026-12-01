package com.smas.backend.dto;

import com.smas.backend.model.Server;
import com.smas.backend.model.ServerStatus;
import java.time.Instant;

/**
 * API representation of a monitored server along with its most recent metric snapshot.
 */
public record ServerResponse(
        Long id,
        String name,
        String hostname,
        String ipAddress,
        ServerStatus status,
        Instant lastSeen,
        Instant createdAt,
        Instant updatedAt,
        MetricResponse latestMetric) {

    public static ServerResponse from(Server server, MetricResponse latestMetric) {
        return new ServerResponse(
                server.getId(),
                server.getName(),
                server.getHostname(),
                server.getIpAddress(),
                server.getStatus(),
                server.getLastSeen(),
                server.getCreatedAt(),
                server.getUpdatedAt(),
                latestMetric);
    }
}
