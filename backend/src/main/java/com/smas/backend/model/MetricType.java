package com.smas.backend.model;

/**
 * Metric categories monitored by SMAS and evaluated by the alert engine.
 */
public enum MetricType {
    CPU,
    MEMORY,
    DISK,
    NETWORK_LATENCY,
    HEARTBEAT
}
