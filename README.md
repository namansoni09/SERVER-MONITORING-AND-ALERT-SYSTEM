# Server Monitoring & Alert System (SMAS)

**Server Monitoring & Alert System (SMAS)** is a lightweight, local-first server monitoring and alerting platform built for educational and demonstration use with **Java**, **Spring Boot**, **REST APIs**, **MySQL**, **OSHI**, **logging**, **alerting**, and **API-key authentication**.

---

## Architecture

SMAS uses a clean, modular local monitoring pipeline:

```text
Monitoring Agent (Java + OSHI)
        │  HTTP POST (JSON + X-API-Key)
        ▼
Spring Boot REST API (Alert Engine + Heartbeat Monitor)
        │  JDBC / Spring Data JPA
        ▼
MySQL Database (servers, metrics, alerts)
        │  REST API (Fetch API + Chart.js)
        ▼
Web Dashboard (HTML / CSS / Vanilla JS)
```

1. **Monitoring Agent (`monitoring-agent/`):** Collects live CPU, RAM, disk, network latency, and system uptime via OSHI on a configurable interval and sends JSON snapshots to the backend.
2. **Spring Boot Backend (`backend/`):** Authenticates agents via `X-API-Key`, stores telemetry in MySQL, evaluates alert thresholds, detects missed heartbeats, and serves dashboard APIs.
3. **MySQL (`database/`):** Stores registered servers, historical metrics, and active/resolved alerts.
4. **Web Dashboard (`dashboard/`):** Displays summary counts, server health cards, historical CPU/RAM/Disk charts, and filterable alerts in real time.

---

## Features

- **Real-time OS & Hardware Monitoring (Java + OSHI):**
  - CPU usage (%)
  - Memory total, used, and usage (%)
  - Disk total, used, and usage (%)
  - Network availability and TCP latency (ms)
  - Hostname, local IPv4 address, OS name, and system uptime (seconds)
- **Spring Boot REST API & Persistence:**
  - Agent registration and periodic metric ingestion protected by configurable `X-API-Key` authentication
  - MySQL 8+ storage (`servers`, `metrics`, `alerts`) with foreign keys and query indexes
- **Alert Engine:**
  - Configurable warning and critical thresholds for CPU, RAM, disk, and network latency
  - Duplicate-alert suppression (updates active alert instead of creating duplicates)
  - Automatic resolution when metrics return to normal
  - Optional SMTP email notifications for `CRITICAL` alerts
- **Offline Server Detection:**
  - Scheduled heartbeat monitor marks silent servers `OFFLINE` and raises a `CRITICAL` `HEARTBEAT` alert
  - Automatically restores `ONLINE` status and resolves the `HEARTBEAT` alert when the agent reconnects
- **Live Web Dashboard:**
  - Summary cards (Total Servers, Online Servers, Offline Servers, Active Alerts)
  - Per-server health cards with progress bars, network latency, uptime, and relative `Last seen`
  - Chart.js historical graph (`CPU %`, `RAM %`, `Disk %`)
  - Filterable Alerts table (`Active`, `All`, `Resolved`)

---

## Technology Stack

| Component | Technologies |
| :--- | :--- |
| **Backend** | Java 21 target, Spring Boot 3.5.0 (Web, Validation, Data JPA, Mail), Maven |
| **Database** | MySQL 8.4+ (H2 in MySQL mode for isolated unit tests) |
| **Monitoring Agent** | Java 21 target, OSHI 6.6.6, `java.net.http.HttpClient`, SLF4J/Logback, Maven |
| **Dashboard** | HTML5, CSS3, Vanilla JavaScript, Fetch API, Chart.js |
| **Testing** | JUnit 5, Spring Boot Test (`MockMvc`, `@DataJpaTest`), Mockito |

---

## Folder Structure

```text
server-monitoring-alert-system/
├── .gitignore
├── README.md
├── backend/
│   ├── pom.xml
│   ├── .env.example
│   └── src/
│       ├── main/java/com/smas/backend/
│       │   ├── config/          # AlertProperties, SchedulingConfig, WebConfig
│       │   ├── controller/      # HealthController, ServerController, MetricController, AlertController, DashboardController
│       │   ├── dto/             # Request/Response records
│       │   ├── exception/       # GlobalExceptionHandler, ResourceNotFoundException
│       │   ├── model/           # Server, Metric, Alert entities & enums
│       │   ├── repository/      # Spring Data JPA repositories
│       │   ├── security/        # AgentApiKeyInterceptor
│       │   └── service/         # ServerService, AlertService, HeartbeatMonitorService, EmailNotificationService
│       ├── main/resources/
│       │   └── application.properties
│       └── test/                # Automated backend tests & application-test.properties
├── monitoring-agent/
│   ├── pom.xml
│   ├── .env.example
│   └── src/
│       ├── main/java/com/smas/agent/
│       │   ├── client/          # Resilient BackendClient (HttpClient)
│       │   ├── collector/       # SystemMetricsCollector (OSHI)
│       │   ├── config/          # AgentConfig
│       │   ├── model/           # MetricSnapshot
│       │   └── AgentApplication.java
│       ├── main/resources/
│       │   ├── agent.properties
│       │   └── logback.xml
│       └── test/                # Agent unit tests
├── dashboard/
│   ├── index.html
│   ├── css/styles.css
│   └── js/app.js
├── database/
│   ├── README.md
│   ├── init.sql
│   └── schema.sql
└── docs/
    └── architecture.md
```

---

## Setup & Startup Instructions

### Prerequisites

- **Java 21+** (JDK)
- **Maven 3.9+**
- **MySQL 8+**
- **Git**

### 1. Database Setup

1. Start your MySQL 8+ server on `localhost:3306`.
2. Initialize the database and tables:
   ```bash
   mysql -h 127.0.0.1 -u root -p < database/schema.sql
   ```
3. Ensure a MySQL user (e.g. `smas_user`) has privileges on `smas_db.*` (see [database/README.md](database/README.md)).

### 2. Backend Configuration & Startup (`backend/`)

Copy `backend/.env.example` to `backend/.env` (git-ignored) or export environment variables:

```properties
SERVER_PORT=8080
DB_URL=jdbc:mysql://localhost:3306/smas_db?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC
DB_USERNAME=your_db_user
DB_PASSWORD=your_db_password
AGENT_API_KEY=your-shared-agent-api-key
```

Start the backend:
```bash
cd backend
mvn spring-boot:run
```
Verify health:
```bash
curl http://localhost:8080/api/health
```

### 3. Monitoring Agent Configuration & Startup (`monitoring-agent/`)

Copy `monitoring-agent/.env.example` to `monitoring-agent/.env` (git-ignored) or export environment variables:

```properties
SMAS_BACKEND_URL=http://localhost:8080
SMAS_AGENT_ID=SERVER-01
SMAS_POLL_INTERVAL_SECONDS=10
SMAS_AGENT_API_KEY=your-shared-agent-api-key
```

Start the agent:
```bash
cd monitoring-agent
mvn exec:java
```
Useful flags:
- `--console-only` — prints metrics to the console without sending HTTP requests
- `--samples=3` — collects a fixed number of samples and exits

### 4. Dashboard Startup (`dashboard/`)

Serve the `dashboard/` folder over HTTP (port `3000`) using either Python or the JDK's built-in `jwebserver`:

```bash
# Option A: JDK 18+ built-in static web server
jwebserver -p 3000 -d ./dashboard

# Option B: Python
cd dashboard
python -m http.server 3000
```
Then open `http://localhost:3000/` in your browser.

---

## Alert System & Offline Detection

- **Threshold Alerts:** On each incoming metric snapshot, `AlertService` checks CPU (`> 80%` WARNING, `>= 92%` CRITICAL), RAM (`> 85%` / `>= 95%`), Disk (`> 90%` / `>= 95%`), and Network Latency (`> 200 ms` / `>= 400 ms`). Repeated violations update the existing `ACTIVE` alert rather than creating duplicates, and alerts automatically transition to `RESOLVED` when values normalize.
- **Offline Heartbeat Detection:** `HeartbeatMonitorService` runs on a configurable schedule (`10s` default) and marks any `ONLINE` server with no metric update within `30s` (`ALERT_OFFLINE_TIMEOUT_SECONDS`) as `OFFLINE`, raising a `CRITICAL` `HEARTBEAT` alert. When the agent reconnects, the server returns to `ONLINE` and the `HEARTBEAT` alert resolves automatically.
- **Optional Email Alerts:** Setting `MAIL_ENABLED=true` and SMTP environment variables enables email notifications when `CRITICAL` alerts are created or escalated.

---

## Configuration Reference

### Backend (`backend/src/main/resources/application.properties`)

| Variable | Default | Description |
| :--- | :--- | :--- |
| `SERVER_PORT` | `8080` | HTTP port for backend REST API |
| `DB_URL` | `jdbc:mysql://localhost:3306/smas_db?...` | MySQL JDBC connection URL |
| `DB_USERNAME` | *(empty)* | MySQL username |
| `DB_PASSWORD` | *(empty)* | MySQL password |
| `AGENT_API_KEY` | *(empty)* | Expected `X-API-Key` for agent endpoints (open if blank) |
| `ALERT_CPU_WARNING` / `ALERT_CPU_CRITICAL` | `80.0` / `92.0` | CPU % thresholds |
| `ALERT_MEMORY_WARNING` / `ALERT_MEMORY_CRITICAL` | `85.0` / `95.0` | RAM % thresholds |
| `ALERT_DISK_WARNING` / `ALERT_DISK_CRITICAL` | `90.0` / `95.0` | Disk % thresholds |
| `ALERT_LATENCY_WARNING_MS` / `ALERT_LATENCY_CRITICAL_MS` | `200.0` / `400.0` | Network latency thresholds (ms) |
| `ALERT_OFFLINE_TIMEOUT_SECONDS` | `30` | Seconds without metrics before marking `OFFLINE` |
| `HEARTBEAT_CHECK_INTERVAL_MS` | `10000` | Scheduler interval for offline detection (ms) |
| `MAIL_ENABLED` | `false` | Enable SMTP emails for `CRITICAL` alerts |
| `MAIL_FROM`, `MAIL_TO`, `MAIL_HOST`, `MAIL_PORT`, `MAIL_USERNAME`, `MAIL_PASSWORD`, `MAIL_SMTP_AUTH`, `MAIL_STARTTLS` | *(disabled)* | Optional SMTP settings |

### Monitoring Agent (`monitoring-agent/src/main/resources/agent.properties`)

| Variable | Default | Description |
| :--- | :--- | :--- |
| `SMAS_AGENT_ID` | `local-server-01` | Logical server identifier |
| `SMAS_BACKEND_URL` | `http://localhost:8080` | Backend base URL |
| `SMAS_POLL_INTERVAL_SECONDS` | `10` | Collection and upload interval |
| `SMAS_AGENT_API_KEY` | *(empty)* | Shared key sent in `X-API-Key` header |
| `SMAS_LATENCY_HOST` / `SMAS_LATENCY_PORT` | `8.8.8.8` / `53` | TCP endpoint probed to measure latency |
| `SMAS_LATENCY_TIMEOUT_MS` | `2000` | Latency probe timeout (ms) |

---

## REST API Endpoints

| Method | Path | Auth | Description |
| :--- | :--- | :--- | :--- |
| `GET` | `/api/health` | Public | Backend liveness check |
| `POST` | `/api/servers/register` | `X-API-Key` | Register or refresh a server |
| `POST` | `/api/metrics` | `X-API-Key` | Ingest a metric snapshot and trigger alert evaluation |
| `GET` | `/api/servers` | Public | List all registered servers with latest metrics |
| `GET` | `/api/servers/{id}` | Public | Get server details and latest metric |
| `GET` | `/api/servers/{id}/metrics?limit=30` | Public | Get recent metric snapshots for a server |
| `GET` | `/api/alerts?status=ACTIVE\|RESOLVED` | Public | List alerts (all or filtered by status) |
| `GET` | `/api/dashboard/summary` | Public | Summary counts (`totalServers`, `onlineServers`, `offlineServers`, `activeAlerts`) |

---

## Testing Procedure

Run all automated tests:

```bash
cd backend
mvn test

cd ../monitoring-agent
mvn test
```

---

## Known Limitations

- Dashboard read endpoints (`/api/servers`, `/api/alerts`, `/api/dashboard/summary`) are intentionally open for local educational use rather than gated behind user login/JWT.
- Network latency uses a TCP socket connect probe (`SMAS_LATENCY_HOST:SMAS_LATENCY_PORT`) rather than ICMP ping, so it works without elevated OS privileges.
- Chart.js is loaded from jsDelivr CDN in `dashboard/index.html`; if offline, summary cards, server cards, and the alerts table still function while the chart displays a fallback notice.

## Future Improvements

- Containerize backend, MySQL, and dashboard with Docker Compose.
- Add dashboard user authentication and per-server customizable thresholds in the database.
- Add data retention / cleanup jobs for historical `metrics` rows.
- Support multiple notification channels (webhook/Slack) in addition to SMTP email.

---

## Documentation

- [System Architecture](docs/architecture.md)
- [Database Setup](database/README.md)
