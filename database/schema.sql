-- ============================================================
-- Server Monitoring & Alert System (SMAS)
-- MySQL Schema Definition
-- ============================================================

CREATE DATABASE IF NOT EXISTS smas_db
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE smas_db;

CREATE TABLE IF NOT EXISTS servers (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    hostname VARCHAR(255) NOT NULL,
    ip_address VARCHAR(45),
    status VARCHAR(20) NOT NULL DEFAULT 'ONLINE',
    last_seen TIMESTAMP NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT uk_servers_name UNIQUE (name),
    INDEX idx_servers_status (status),
    INDEX idx_servers_last_seen (last_seen)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS metrics (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    server_id BIGINT NOT NULL,
    cpu_usage DOUBLE NOT NULL,
    memory_usage DOUBLE NOT NULL,
    disk_usage DOUBLE NOT NULL,
    network_latency DOUBLE NULL,
    uptime_seconds BIGINT NOT NULL,
    recorded_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_metrics_server FOREIGN KEY (server_id)
        REFERENCES servers (id) ON DELETE CASCADE,
    INDEX idx_metrics_server_recorded (server_id, recorded_at DESC)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS alerts (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    server_id BIGINT NOT NULL,
    metric_type VARCHAR(30) NOT NULL,
    current_value DOUBLE NULL,
    threshold_value DOUBLE NULL,
    severity VARCHAR(20) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    message VARCHAR(500) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    resolved_at TIMESTAMP NULL,
    CONSTRAINT fk_alerts_server FOREIGN KEY (server_id)
        REFERENCES servers (id) ON DELETE CASCADE,
    INDEX idx_alerts_server_metric_status (server_id, metric_type, status),
    INDEX idx_alerts_status_created (status, created_at DESC)
) ENGINE=InnoDB;
