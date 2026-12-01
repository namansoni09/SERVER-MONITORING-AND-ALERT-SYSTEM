package com.smas.backend.service;

import com.smas.backend.model.Alert;
import com.smas.backend.model.AlertSeverity;
import com.smas.backend.model.MetricType;
import java.util.Locale;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

/**
 * Optional email notifier for CRITICAL alerts.
 * Disabled by default unless MAIL_ENABLED=true and MAIL_TO are configured.
 */
@Service
public class EmailNotificationService {

    private static final Logger log = LoggerFactory.getLogger(EmailNotificationService.class);

    private final ObjectProvider<JavaMailSender> mailSenderProvider;
    private final boolean enabled;
    private final String fromAddress;
    private final String toAddress;

    public EmailNotificationService(
            ObjectProvider<JavaMailSender> mailSenderProvider,
            @Value("${smas.mail.enabled:false}") boolean enabled,
            @Value("${smas.mail.from:smas-alerts@localhost}") String fromAddress,
            @Value("${smas.mail.to:}") String toAddress) {
        this.mailSenderProvider = mailSenderProvider;
        this.enabled = enabled;
        this.fromAddress = fromAddress;
        this.toAddress = toAddress;
    }

    /**
     * Sends an email notification when a CRITICAL alert is raised, swallowing SMTP
     * errors so internal alerting never fails.
     */
    public void sendCriticalAlert(Alert alert) {
        if (alert == null || alert.getSeverity() != AlertSeverity.CRITICAL) {
            return;
        }
        if (!enabled) {
            log.debug("Email alerts disabled; skipping email for server='{}' metric={}.",
                    alert.getServer().getName(), alert.getMetricType());
            return;
        }
        if (toAddress == null || toAddress.isBlank()) {
            log.warn("MAIL_ENABLED=true but MAIL_TO is blank; skipping email notification.");
            return;
        }

        JavaMailSender mailSender = mailSenderProvider.getIfAvailable();
        if (mailSender == null) {
            log.warn("JavaMailSender bean is unavailable; skipping email notification.");
            return;
        }

        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(fromAddress);
            message.setTo(toAddress);
            message.setSubject(String.format(
                    "[SMAS CRITICAL] %s - %s",
                    alert.getServer().getName(),
                    alert.getMetricType()));
            message.setText(formatAlertBody(alert));

            mailSender.send(message);
            log.info("Sent CRITICAL alert email to {} for server='{}' metric={}.",
                    toAddress, alert.getServer().getName(), alert.getMetricType());
        } catch (RuntimeException ex) {
            log.error("Failed to send CRITICAL alert email for server='{}': {}",
                    alert.getServer().getName(), ex.getMessage());
        }
    }

    String formatAlertBody(Alert alert) {
        String unit = unitFor(alert.getMetricType());
        String current = alert.getCurrentValue() == null
                ? "N/A"
                : String.format(Locale.US, "%.2f%s", alert.getCurrentValue(), unit);
        String threshold = alert.getThresholdValue() == null
                ? "N/A"
                : String.format(Locale.US, "%.2f%s", alert.getThresholdValue(), unit);

        return String.format(
                "Server Monitoring Alert%n%nServer: %s%nMetric: %s%nCurrent: %s%nThreshold: %s%nSeverity: %s%nMessage: %s",
                alert.getServer().getName(),
                alert.getMetricType(),
                current,
                threshold,
                alert.getSeverity(),
                alert.getMessage());
    }

    private static String unitFor(MetricType type) {
        if (type == MetricType.NETWORK_LATENCY) {
            return " ms";
        }
        if (type == MetricType.HEARTBEAT) {
            return "s";
        }
        return "%";
    }
}
