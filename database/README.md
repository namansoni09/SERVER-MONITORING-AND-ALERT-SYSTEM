# Database Setup (`database/`)

This directory holds MySQL database scripts and documentation for the **Server Monitoring & Alert System (SMAS)**.

## Engine & Schema

- **Database Engine:** MySQL 8+
- **Database Name:** `smas_db`
- **Tables:**
  - `servers` — Registered servers, hostnames, IP addresses, `ONLINE`/`OFFLINE` status, and `last_seen` heartbeat timestamps (`uk_servers_name`, `idx_servers_status`, `idx_servers_last_seen`).
  - `metrics` — Time-series snapshots (`cpu_usage`, `memory_usage`, `disk_usage`, `network_latency`, `uptime_seconds`, `recorded_at`) linked via `fk_metrics_server` (`idx_metrics_server_recorded`).
  - `alerts` — Active and resolved threshold/offline alerts (`metric_type`, `current_value`, `threshold_value`, `severity`, `status`, `message`, `created_at`, `resolved_at`) linked via `fk_alerts_server` (`idx_alerts_server_metric_status`, `idx_alerts_status_created`).

## Local Setup

1. Ensure MySQL 8+ is installed and running on `localhost:3306`.
2. Initialize the database and tables:
   ```bash
   mysql -h 127.0.0.1 -u root -p < database/schema.sql
   ```
3. Create a dedicated database user (for example, `smas_user`) with privileges on `smas_db.*`, then set `DB_URL`, `DB_USERNAME`, and `DB_PASSWORD` via environment variables or an untracked `backend/.env` file (see `backend/.env.example`).
4. **Never commit real passwords or `.env` files to Git.**

## Files

- `init.sql` — Database creation bootstrap script (`CREATE DATABASE IF NOT EXISTS smas_db`).
- `schema.sql` — Full MySQL schema DDL (`servers`, `metrics`, `alerts`) with foreign keys and indexes.
