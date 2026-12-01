package com.smas.agent.model;

import java.time.Instant;
import java.util.Locale;

/**
 * Snapshot of OS and hardware metrics collected by the monitoring agent.
 */
public record MetricSnapshot(
        String serverName,
        String hostname,
        String ipAddress,
        String operatingSystem,
        double cpuUsage,
        long memoryTotalBytes,
        long memoryUsedBytes,
        double memoryUsage,
        long diskTotalBytes,
        long diskUsedBytes,
        double diskUsage,
        boolean networkAvailable,
        Double networkLatency,
        long uptimeSeconds,
        Instant collectedAt) {

    public String toJson() {
        String latencyJson = networkLatency == null
                ? "null"
                : String.format(Locale.US, "%.2f", networkLatency);

        return String.format(
                Locale.US,
                "{\"serverName\":\"%s\",\"hostname\":\"%s\",\"ipAddress\":\"%s\","
                        + "\"operatingSystem\":\"%s\",\"cpuUsage\":%.2f,"
                        + "\"memoryTotalBytes\":%d,\"memoryUsedBytes\":%d,\"memoryUsage\":%.2f,"
                        + "\"diskTotalBytes\":%d,\"diskUsedBytes\":%d,\"diskUsage\":%.2f,"
                        + "\"networkAvailable\":%s,\"networkLatency\":%s,"
                        + "\"uptimeSeconds\":%d,\"collectedAt\":\"%s\"}",
                escapeJson(serverName),
                escapeJson(hostname),
                escapeJson(ipAddress),
                escapeJson(operatingSystem),
                cpuUsage,
                memoryTotalBytes,
                memoryUsedBytes,
                memoryUsage,
                diskTotalBytes,
                diskUsedBytes,
                diskUsage,
                networkAvailable,
                latencyJson,
                uptimeSeconds,
                collectedAt.toString());
    }

    private static String escapeJson(String value) {
        if (value == null) {
            return "";
        }
        return value
                .replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\r", "\\r")
                .replace("\n", "\\n");
    }
}
