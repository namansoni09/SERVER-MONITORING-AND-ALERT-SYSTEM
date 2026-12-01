package com.smas.backend.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Request payload sent periodically by a monitoring agent with system metrics.
 */
public record MetricIngestRequest(
        @NotBlank(message = "serverName is required")
        @Size(max = 100, message = "serverName must be at most 100 characters")
        String serverName,

        @Size(max = 255, message = "hostname must be at most 255 characters")
        String hostname,

        @Size(max = 45, message = "ipAddress must be at most 45 characters")
        String ipAddress,

        @NotNull(message = "cpuUsage is required")
        @DecimalMin(value = "0.0", message = "cpuUsage must be >= 0")
        @DecimalMax(value = "100.0", message = "cpuUsage must be <= 100")
        Double cpuUsage,

        @NotNull(message = "memoryUsage is required")
        @DecimalMin(value = "0.0", message = "memoryUsage must be >= 0")
        @DecimalMax(value = "100.0", message = "memoryUsage must be <= 100")
        Double memoryUsage,

        @NotNull(message = "diskUsage is required")
        @DecimalMin(value = "0.0", message = "diskUsage must be >= 0")
        @DecimalMax(value = "100.0", message = "diskUsage must be <= 100")
        Double diskUsage,

        @DecimalMin(value = "0.0", message = "networkLatency must be >= 0")
        Double networkLatency,

        @NotNull(message = "uptimeSeconds is required")
        @Min(value = 0, message = "uptimeSeconds must be >= 0")
        Long uptimeSeconds) {
}
