package com.smas.backend.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * Configurable thresholds and offline detection timings for SMAS alerting.
 */
@Component
@ConfigurationProperties(prefix = "smas.alerts")
public class AlertProperties {

    private double cpuWarning = 80.0;
    private double cpuCritical = 92.0;
    private double memoryWarning = 85.0;
    private double memoryCritical = 95.0;
    private double diskWarning = 90.0;
    private double diskCritical = 95.0;
    private double latencyWarningMs = 200.0;
    private double latencyCriticalMs = 400.0;
    private long offlineTimeoutSeconds = 30L;

    public double getCpuWarning() {
        return cpuWarning;
    }

    public void setCpuWarning(double cpuWarning) {
        this.cpuWarning = cpuWarning;
    }

    public double getCpuCritical() {
        return cpuCritical;
    }

    public void setCpuCritical(double cpuCritical) {
        this.cpuCritical = cpuCritical;
    }

    public double getMemoryWarning() {
        return memoryWarning;
    }

    public void setMemoryWarning(double memoryWarning) {
        this.memoryWarning = memoryWarning;
    }

    public double getMemoryCritical() {
        return memoryCritical;
    }

    public void setMemoryCritical(double memoryCritical) {
        this.memoryCritical = memoryCritical;
    }

    public double getDiskWarning() {
        return diskWarning;
    }

    public void setDiskWarning(double diskWarning) {
        this.diskWarning = diskWarning;
    }

    public double getDiskCritical() {
        return diskCritical;
    }

    public void setDiskCritical(double diskCritical) {
        this.diskCritical = diskCritical;
    }

    public double getLatencyWarningMs() {
        return latencyWarningMs;
    }

    public void setLatencyWarningMs(double latencyWarningMs) {
        this.latencyWarningMs = latencyWarningMs;
    }

    public double getLatencyCriticalMs() {
        return latencyCriticalMs;
    }

    public void setLatencyCriticalMs(double latencyCriticalMs) {
        this.latencyCriticalMs = latencyCriticalMs;
    }

    public long getOfflineTimeoutSeconds() {
        return offlineTimeoutSeconds;
    }

    public void setOfflineTimeoutSeconds(long offlineTimeoutSeconds) {
        this.offlineTimeoutSeconds = offlineTimeoutSeconds;
    }
}
