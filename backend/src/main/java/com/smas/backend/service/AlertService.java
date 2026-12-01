package com.smas.backend.service;

import com.smas.backend.config.AlertProperties;
import com.smas.backend.dto.AlertResponse;
import com.smas.backend.model.Alert;
import com.smas.backend.model.AlertSeverity;
import com.smas.backend.model.AlertStatus;
import com.smas.backend.model.Metric;
import com.smas.backend.model.MetricType;
import com.smas.backend.model.Server;
import com.smas.backend.repository.AlertRepository;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Evaluates incoming metrics against configured thresholds, creates/updates active alerts
 * without duplicates, and resolves alerts when values return to normal.
 */
@Service
public class AlertService {

    private static final Logger log = LoggerFactory.getLogger(AlertService.class);

    private final AlertRepository alertRepository;
    private final AlertProperties alertProperties;
    private final EmailNotificationService emailNotificationService;

    public AlertService(
            AlertRepository alertRepository,
            AlertProperties alertProperties,
            EmailNotificationService emailNotificationService) {
        this.alertRepository = alertRepository;
        this.alertProperties = alertProperties;
        this.emailNotificationService = emailNotificationService;
    }

    /**
     * Evaluates CPU, RAM, disk, and latency thresholds for a newly recorded metric snapshot.
     */
    @Transactional
    public void evaluateMetrics(Server server, Metric metric) {
        evaluateThreshold(
                server,
                MetricType.CPU,
                metric.getCpuUsage(),
                alertProperties.getCpuWarning(),
                alertProperties.getCpuCritical(),
                "%");

        evaluateThreshold(
                server,
                MetricType.MEMORY,
                metric.getMemoryUsage(),
                alertProperties.getMemoryWarning(),
                alertProperties.getMemoryCritical(),
                "%");

        evaluateThreshold(
                server,
                MetricType.DISK,
                metric.getDiskUsage(),
                alertProperties.getDiskWarning(),
                alertProperties.getDiskCritical(),
                "%");

        if (metric.getNetworkLatency() != null) {
            evaluateThreshold(
                    server,
                    MetricType.NETWORK_LATENCY,
                    metric.getNetworkLatency(),
                    alertProperties.getLatencyWarningMs(),
                    alertProperties.getLatencyCriticalMs(),
                    " ms");
        }
    }

    /**
     * Creates or updates a CRITICAL offline heartbeat alert for a silent server.
     */
    @Transactional
    public void triggerOfflineAlert(Server server) {
        Optional<Alert> existing = alertRepository.findFirstByServer_IdAndMetricTypeAndStatusOrderByCreatedAtDesc(
                server.getId(), MetricType.HEARTBEAT, AlertStatus.ACTIVE);

        String message = String.format(
                "Server '%s' has not sent a heartbeat in over %d seconds and is marked OFFLINE.",
                server.getName(),
                alertProperties.getOfflineTimeoutSeconds());

        if (existing.isPresent()) {
            Alert alert = existing.get();
            alert.setMessage(message);
            alertRepository.save(alert);
            return;
        }

        Alert alert = new Alert(
                server,
                MetricType.HEARTBEAT,
                null,
                (double) alertProperties.getOfflineTimeoutSeconds(),
                AlertSeverity.CRITICAL,
                message);
        Alert saved = alertRepository.save(alert);
        log.warn("Alert created [CRITICAL] server='{}' metric=HEARTBEAT: {}", server.getName(), message);
        emailNotificationService.sendCriticalAlert(saved);
    }

    /**
     * Resolves an active offline heartbeat alert when a server reconnects.
     */
    @Transactional
    public void resolveOfflineAlert(Server server) {
        alertRepository.findFirstByServer_IdAndMetricTypeAndStatusOrderByCreatedAtDesc(
                        server.getId(), MetricType.HEARTBEAT, AlertStatus.ACTIVE)
                .ifPresent(alert -> {
                    alert.setStatus(AlertStatus.RESOLVED);
                    alert.setResolvedAt(Instant.now());
                    alertRepository.save(alert);
                    log.info("Alert resolved server='{}' metric=HEARTBEAT (server back ONLINE).", server.getName());
                });
    }

    @Transactional(readOnly = true)
    public List<AlertResponse> getAlerts(AlertStatus status) {
        List<Alert> alerts = status == null
                ? alertRepository.findAllWithServerOrderByCreatedAtDesc()
                : alertRepository.findByStatusWithServerOrderByCreatedAtDesc(status);
        return alerts.stream().map(AlertResponse::from).toList();
    }

    private void evaluateThreshold(
            Server server,
            MetricType metricType,
            double currentValue,
            double warningThreshold,
            double criticalThreshold,
            String unit) {

        Optional<Alert> existingOpt = alertRepository.findFirstByServer_IdAndMetricTypeAndStatusOrderByCreatedAtDesc(
                server.getId(), metricType, AlertStatus.ACTIVE);

        if (currentValue > warningThreshold) {
            AlertSeverity severity = currentValue >= criticalThreshold
                    ? AlertSeverity.CRITICAL
                    : AlertSeverity.WARNING;

            String message = String.format(
                    "%s usage on '%s' is %.2f%s (threshold: %.2f%s)",
                    metricType.name(),
                    server.getName(),
                    currentValue,
                    unit,
                    warningThreshold,
                    unit);

            if (existingOpt.isPresent()) {
                Alert active = existingOpt.get();
                AlertSeverity previousSeverity = active.getSeverity();
                active.setCurrentValue(currentValue);
                active.setThresholdValue(warningThreshold);
                active.setSeverity(severity);
                active.setMessage(message);
                Alert saved = alertRepository.save(active);
                log.debug("Updated existing active {} alert for server='{}'.", metricType, server.getName());
                if (previousSeverity != AlertSeverity.CRITICAL && severity == AlertSeverity.CRITICAL) {
                    emailNotificationService.sendCriticalAlert(saved);
                }
            } else {
                Alert created = new Alert(server, metricType, currentValue, warningThreshold, severity, message);
                Alert saved = alertRepository.save(created);
                log.warn("Alert created [{}] server='{}' metric={} value={}{} (threshold={}{}).",
                        severity, server.getName(), metricType, currentValue, unit, warningThreshold, unit);
                if (severity == AlertSeverity.CRITICAL) {
                    emailNotificationService.sendCriticalAlert(saved);
                }
            }
        } else if (existingOpt.isPresent()) {
            Alert active = existingOpt.get();
            active.setCurrentValue(currentValue);
            active.setStatus(AlertStatus.RESOLVED);
            active.setResolvedAt(Instant.now());
            alertRepository.save(active);
            log.info("Alert resolved server='{}' metric={} currentValue={}{} (threshold={}{}).",
                    server.getName(), metricType, currentValue, unit, warningThreshold, unit);
        }
    }
}
