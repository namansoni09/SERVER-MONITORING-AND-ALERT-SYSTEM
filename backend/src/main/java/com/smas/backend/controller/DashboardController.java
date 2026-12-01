package com.smas.backend.controller;

import com.smas.backend.dto.DashboardSummaryResponse;
import com.smas.backend.model.AlertStatus;
import com.smas.backend.model.ServerStatus;
import com.smas.backend.repository.AlertRepository;
import com.smas.backend.repository.ServerRepository;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST endpoint providing summary counts for the SMAS dashboard.
 */
@RestController
@RequestMapping("/api/dashboard")
public class DashboardController {

    private final ServerRepository serverRepository;
    private final AlertRepository alertRepository;

    public DashboardController(ServerRepository serverRepository, AlertRepository alertRepository) {
        this.serverRepository = serverRepository;
        this.alertRepository = alertRepository;
    }

    @GetMapping("/summary")
    public DashboardSummaryResponse getSummary() {
        long totalServers = serverRepository.count();
        long onlineServers = serverRepository.countByStatus(ServerStatus.ONLINE);
        long offlineServers = serverRepository.countByStatus(ServerStatus.OFFLINE);
        long activeAlerts = alertRepository.countByStatus(AlertStatus.ACTIVE);
        return new DashboardSummaryResponse(totalServers, onlineServers, offlineServers, activeAlerts);
    }
}
