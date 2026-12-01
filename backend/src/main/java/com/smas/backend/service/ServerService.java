package com.smas.backend.service;

import com.smas.backend.dto.MetricIngestRequest;
import com.smas.backend.dto.MetricResponse;
import com.smas.backend.dto.ServerRegistrationRequest;
import com.smas.backend.dto.ServerResponse;
import com.smas.backend.exception.ResourceNotFoundException;
import com.smas.backend.model.Metric;
import com.smas.backend.model.Server;
import com.smas.backend.model.ServerStatus;
import com.smas.backend.repository.MetricRepository;
import com.smas.backend.repository.ServerRepository;
import java.time.Instant;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Manages server registration, metric ingestion, and dashboard read queries.
 */
@Service
public class ServerService {

    private static final Logger log = LoggerFactory.getLogger(ServerService.class);
    private static final int MAX_HISTORY_LIMIT = 200;

    private final ServerRepository serverRepository;
    private final MetricRepository metricRepository;
    private final AlertService alertService;

    public ServerService(
            ServerRepository serverRepository,
            MetricRepository metricRepository,
            AlertService alertService) {
        this.serverRepository = serverRepository;
        this.metricRepository = metricRepository;
        this.alertService = alertService;
    }

    @Transactional
    public ServerResponse registerServer(ServerRegistrationRequest request) {
        Instant now = Instant.now();
        Server server = serverRepository.findByName(request.serverName())
                .orElseGet(() -> new Server(request.serverName(), request.hostname(), request.ipAddress()));

        boolean isNew = server.getId() == null;
        server.setHostname(request.hostname());
        if (request.ipAddress() != null && !request.ipAddress().isBlank()) {
            server.setIpAddress(request.ipAddress());
        }
        if (server.getStatus() == ServerStatus.OFFLINE) {
            log.info("Server '{}' came back ONLINE via registration.", server.getName());
        }
        server.setStatus(ServerStatus.ONLINE);
        server.setLastSeen(now);

        Server saved = serverRepository.save(server);
        alertService.resolveOfflineAlert(saved);
        if (isNew) {
            log.info("Registered new server '{}' (id={}, hostname={}, ip={}).",
                    saved.getName(), saved.getId(), saved.getHostname(), saved.getIpAddress());
        } else {
            log.info("Refreshed registration for server '{}' (id={}).", saved.getName(), saved.getId());
        }

        MetricResponse latestMetric = metricRepository.findTopByServer_IdOrderByRecordedAtDesc(saved.getId())
                .map(MetricResponse::from)
                .orElse(null);
        return ServerResponse.from(saved, latestMetric);
    }

    @Transactional
    public MetricResponse recordMetric(MetricIngestRequest request) {
        Instant now = Instant.now();
        Server server = serverRepository.findByName(request.serverName())
                .orElseGet(() -> {
                    String host = (request.hostname() != null && !request.hostname().isBlank())
                            ? request.hostname()
                            : request.serverName();
                    Server created = new Server(request.serverName(), host, request.ipAddress());
                    log.info("Auto-registered server '{}' upon receiving metric.", request.serverName());
                    return created;
                });

        if (request.hostname() != null && !request.hostname().isBlank()) {
            server.setHostname(request.hostname());
        }
        if (request.ipAddress() != null && !request.ipAddress().isBlank()) {
            server.setIpAddress(request.ipAddress());
        }
        if (server.getStatus() == ServerStatus.OFFLINE) {
            log.info("Server '{}' is back ONLINE after receiving new metrics.", server.getName());
        }
        server.setStatus(ServerStatus.ONLINE);
        server.setLastSeen(now);
        Server savedServer = serverRepository.save(server);

        Metric metric = new Metric(
                savedServer,
                request.cpuUsage(),
                request.memoryUsage(),
                request.diskUsage(),
                request.networkLatency(),
                request.uptimeSeconds());
        metric.setRecordedAt(now);
        Metric savedMetric = metricRepository.save(metric);

        log.info(
                "Metric received for server='{}': cpu={}%, ram={}%, disk={}%, latency={}ms, uptime={}s",
                savedServer.getName(),
                savedMetric.getCpuUsage(),
                savedMetric.getMemoryUsage(),
                savedMetric.getDiskUsage(),
                savedMetric.getNetworkLatency(),
                savedMetric.getUptimeSeconds());

        alertService.resolveOfflineAlert(savedServer);
        alertService.evaluateMetrics(savedServer, savedMetric);

        return MetricResponse.from(savedMetric);
    }

    @Transactional(readOnly = true)
    public List<ServerResponse> getAllServers() {
        return serverRepository.findAll().stream()
                .map(server -> {
                    MetricResponse latest = metricRepository
                            .findTopByServer_IdOrderByRecordedAtDesc(server.getId())
                            .map(MetricResponse::from)
                            .orElse(null);
                    return ServerResponse.from(server, latest);
                })
                .toList();
    }

    @Transactional(readOnly = true)
    public ServerResponse getServerById(Long id) {
        Server server = serverRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Server not found with id: " + id));
        MetricResponse latest = metricRepository
                .findTopByServer_IdOrderByRecordedAtDesc(server.getId())
                .map(MetricResponse::from)
                .orElse(null);
        return ServerResponse.from(server, latest);
    }

    @Transactional(readOnly = true)
    public List<MetricResponse> getServerMetrics(Long serverId, int limit) {
        if (!serverRepository.existsById(serverId)) {
            throw new ResourceNotFoundException("Server not found with id: " + serverId);
        }
        int safeLimit = Math.max(1, Math.min(limit, MAX_HISTORY_LIMIT));
        return metricRepository.findByServer_IdOrderByRecordedAtDesc(serverId, PageRequest.of(0, safeLimit))
                .stream()
                .map(MetricResponse::from)
                .toList();
    }
}
