# SMAS System Architecture

## 1. Purpose

The **Server Monitoring & Alert System (SMAS)** is a modular, educational monitoring platform that collects host-level OS metrics from one or more machines, persists time-series telemetry in MySQL, evaluates threshold and heartbeat rules, optionally sends critical email alerts, and renders live operational status on a web dashboard.

---

## 2. High-Level System Architecture

```text
+-----------------------+       HTTP / JSON        +------------------------+       JDBC / JPA       +------------------+
|  Monitoring Agent(s)  |  --------------------->  |   Spring Boot Backend  |  ------------------->  |  MySQL Database  |
|  (Java 21 + OSHI)     |      (X-API-Key)         |  (REST API, Alerts,    |                        |    (smas_db)     |
+-----------------------+                          |   Heartbeat Monitor)   |                        +------------------+
                                                   +------------------------+
                                                              ^
                                                              | HTTP / REST (Fetch API)
                                                              |
                                                   +------------------------+
                                                   |     Web Dashboard      |
                                                   |  (HTML / CSS / JS +    |
                                                   |       Chart.js)        |
                                                   +------------------------+
```

---

## 3. Component Responsibilities

### 3.1 Monitoring Agent (`monitoring-agent/`)
- **Technology:** Java 21 target, OSHI 6.6.6, `java.net.http.HttpClient`, SLF4J/Logback, Maven.
- **Modules:**
  - `AgentConfig` — Resolves settings from `agent.properties`, optional `.env`, and environment variables (`SMAS_AGENT_ID`, `SMAS_BACKEND_URL`, `SMAS_POLL_INTERVAL_SECONDS`, `SMAS_AGENT_API_KEY`).
  - `SystemMetricsCollector` — Collects CPU %, RAM total/used/%, disk total/used/%, TCP network latency, hostname, IPv4 address, OS string, and uptime via OSHI.
  - `BackendClient` — Posts to `/api/servers/register` and `/api/metrics` with `X-API-Key`, catching network/HTTP failures gracefully so temporary backend outages never crash the agent.

### 3.2 Backend Service (`backend/`)
- **Technology:** Java 21 target, Spring Boot 3.5.0 (Web, Validation, Data JPA, Mail), MySQL Connector/J, Maven.
- **Layers:**
  - **Controllers:** `HealthController`, `ServerController`, `MetricController`, `AlertController`, `DashboardController`.
  - **Security:** `AgentApiKeyInterceptor` validates `X-API-Key` on `POST /api/servers/register` and `POST /api/metrics` using constant-time comparison when `AGENT_API_KEY` is set.
  - **Services:**
    - `ServerService` — Handles server registration/auto-registration, `ONLINE` recovery, `lastSeen` updates, metric persistence, and dashboard queries.
    - `AlertService` — Evaluates CPU, RAM, disk, and latency thresholds, suppresses duplicate active alerts, escalates `WARNING` to `CRITICAL`, and auto-resolves alerts when metrics normalize.
    - `HeartbeatMonitorService` — Scheduled scanner (`@Scheduled`) that marks `ONLINE` servers `OFFLINE` after `offlineTimeoutSeconds` and triggers `CRITICAL` `HEARTBEAT` alerts.
    - `EmailNotificationService` — Optional `JavaMailSender` integration for `CRITICAL` alerts when `MAIL_ENABLED=true`.
  - **Exception Handling:** `GlobalExceptionHandler` maps validation (`400`), missing entities (`404`), database errors (`503`), and unexpected errors (`500`) to clean JSON responses.

### 3.3 Database (`database/`)
- **Technology:** MySQL 8.4+.
- **Tables & Relationships:**
  - `servers` (1) ──< (N) `metrics` (`fk_metrics_server`, `idx_metrics_server_recorded`)
  - `servers` (1) ──< (N) `alerts` (`fk_alerts_server`, `idx_alerts_server_metric_status`, `idx_alerts_status_created`)

### 3.4 Frontend Dashboard (`dashboard/`)
- **Technology:** HTML5, CSS3, Vanilla JavaScript (Fetch API), Chart.js.
- **Behavior:** Polls `/api/health`, `/api/dashboard/summary`, `/api/servers`, `/api/alerts`, and `/api/servers/{id}/metrics` every 5 seconds to display live server health, active/resolved alerts, and historical metric trends.

---

## 4. Security & Configuration Principles

- Clean separation across `monitoring-agent`, `backend`, `database`, and `dashboard`.
- **No hardcoded credentials:** Database passwords, `AGENT_API_KEY`, and SMTP credentials are loaded from environment variables or git-ignored `.env` files (documented via `.env.example`).
- Graceful degradation when optional email or backend connectivity is temporarily unavailable.
