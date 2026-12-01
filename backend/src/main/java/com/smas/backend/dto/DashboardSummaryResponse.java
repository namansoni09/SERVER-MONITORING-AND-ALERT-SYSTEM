package com.smas.backend.dto;

/**
 * Aggregate counts displayed in the top summary cards of the SMAS dashboard.
 */
public record DashboardSummaryResponse(
        long totalServers,
        long onlineServers,
        long offlineServers,
        long activeAlerts) {
}
