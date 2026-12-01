package com.smas.backend.dto;

import com.smas.backend.model.Alert;
import com.smas.backend.model.AlertSeverity;
import com.smas.backend.model.AlertStatus;
import com.smas.backend.model.MetricType;
import java.time.Instant;

/**
 * API representation of an active or resolved alert.
 */
public record AlertResponse(
        Long id,
        Long serverId,
        String serverName,
        MetricType metricType,
        Double currentValue,
        Double thresholdValue,
        AlertSeverity severity,
        AlertStatus status,
        String message,
        Instant createdAt,
        Instant resolvedAt) {

    public static AlertResponse from(Alert alert) {
        return new AlertResponse(
                alert.getId(),
                alert.getServerId(),
                alert.getServer() != null ? alert.getServer().getName() : null,
                alert.getMetricType(),
                alert.getCurrentValue(),
                alert.getThresholdValue(),
                alert.getSeverity(),
                alert.getStatus(),
                alert.getMessage(),
                alert.getCreatedAt(),
                alert.getResolvedAt());
    }
}
