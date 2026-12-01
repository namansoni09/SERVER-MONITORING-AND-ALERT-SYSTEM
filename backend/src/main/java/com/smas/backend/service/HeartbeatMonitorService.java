package com.smas.backend.service;

import com.smas.backend.config.AlertProperties;
import com.smas.backend.model.Server;
import com.smas.backend.model.ServerStatus;
import com.smas.backend.repository.ServerRepository;
import java.time.Instant;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Periodically scans registered servers and marks stale hosts OFFLINE when heartbeats stop.
 */
@Service
public class HeartbeatMonitorService {

    private static final Logger log = LoggerFactory.getLogger(HeartbeatMonitorService.class);

    private final ServerRepository serverRepository;
    private final AlertService alertService;
    private final AlertProperties alertProperties;

    public HeartbeatMonitorService(
            ServerRepository serverRepository,
            AlertService alertService,
            AlertProperties alertProperties) {
        this.serverRepository = serverRepository;
        this.alertService = alertService;
        this.alertProperties = alertProperties;
    }

    /**
     * Scheduled task that checks for servers whose lastSeen timestamp has expired.
     */
    @Scheduled(fixedDelayString = "${smas.alerts.heartbeat-check-interval-ms:10000}")
    @Transactional
    public void detectOfflineServers() {
        long timeoutSeconds = alertProperties.getOfflineTimeoutSeconds();
        Instant cutoff = Instant.now().minusSeconds(timeoutSeconds);

        try {
            List<Server> staleServers = serverRepository.findByStatusAndLastSeenBefore(ServerStatus.ONLINE, cutoff);
            for (Server server : staleServers) {
                server.setStatus(ServerStatus.OFFLINE);
                serverRepository.save(server);
                log.warn(
                        "Server '{}' marked OFFLINE (lastSeen={}, timeout={}s).",
                        server.getName(),
                        server.getLastSeen(),
                        timeoutSeconds);
                alertService.triggerOfflineAlert(server);
            }
        } catch (DataAccessException ex) {
            log.error("Database error during scheduled heartbeat check: {}", ex.getMessage());
        }
    }
}
