const API_BASE_URL = "http://localhost:8080/api";
const REFRESH_INTERVAL_MS = 5000;

let selectedServerId = null;
let alertFilter = "ACTIVE";
let metricsChart = null;

async function fetchJson(path) {
    const response = await fetch(`${API_BASE_URL}${path}`);
    if (!response.ok) {
        throw new Error(`HTTP ${response.status} on ${path}`);
    }
    return response.json();
}

function escapeHtml(value) {
    return String(value ?? "")
        .replace(/&/g, "&amp;")
        .replace(/</g, "&lt;")
        .replace(/>/g, "&gt;")
        .replace(/"/g, "&quot;")
        .replace(/'/g, "&#39;");
}

function formatRelativeTime(isoString) {
    if (!isoString) return "Never";
    const diffSeconds = Math.max(0, Math.floor((Date.now() - new Date(isoString).getTime()) / 1000));
    if (diffSeconds < 5) return "just now";
    if (diffSeconds < 60) return `${diffSeconds}s ago`;
    const mins = Math.floor(diffSeconds / 60);
    if (mins < 60) return `${mins}m ago`;
    const hours = Math.floor(mins / 60);
    if (hours < 24) return `${hours}h ${mins % 60}m ago`;
    return `${Math.floor(hours / 24)}d ago`;
}

function formatUptime(seconds) {
    if (seconds == null) return "--";
    const h = Math.floor(seconds / 3600);
    const m = Math.floor((seconds % 3600) / 60);
    const s = seconds % 60;
    if (h > 0) return `${h}h ${m}m`;
    if (m > 0) return `${m}m ${s}s`;
    return `${s}s`;
}

function formatNumber(val, suffix = "") {
    if (val == null || Number.isNaN(Number(val))) return "N/A";
    return `${Number(val).toFixed(1)}${suffix}`;
}

function barClass(value, warnThreshold) {
    if (value == null) return "";
    if (value >= 95) return "crit";
    if (value > warnThreshold) return "warn";
    return "";
}

function setBackendStatus(online, text) {
    const el = document.getElementById("backend-status");
    if (!el) return;
    el.innerHTML = `
        <span class="dot ${online ? "dot-online" : "dot-offline"}"></span>
        <span>Backend: ${escapeHtml(text)}</span>
    `;
}

function showError(message) {
    const banner = document.getElementById("error-banner");
    if (!banner) return;
    if (!message) {
        banner.classList.add("hidden");
        banner.textContent = "";
    } else {
        banner.classList.remove("hidden");
        banner.textContent = message;
    }
}

function renderSummary(summary) {
    document.getElementById("summary-total").textContent = summary.totalServers ?? 0;
    document.getElementById("summary-online").textContent = summary.onlineServers ?? 0;
    document.getElementById("summary-offline").textContent = summary.offlineServers ?? 0;
    document.getElementById("summary-alerts").textContent = summary.activeAlerts ?? 0;
}

function renderServerSelector(servers) {
    const select = document.getElementById("server-select");
    if (!select) return;

    if (!servers.length) {
        select.innerHTML = `<option value="">No servers registered</option>`;
        selectedServerId = null;
        return;
    }

    if (selectedServerId == null || !servers.some((s) => s.id === selectedServerId)) {
        selectedServerId = servers[0].id;
    }

    select.innerHTML = servers
        .map(
            (s) =>
                `<option value="${s.id}" ${s.id === selectedServerId ? "selected" : ""}>${escapeHtml(s.name)} (${escapeHtml(s.status)})</option>`
        )
        .join("");
}

function renderServers(servers) {
    const grid = document.getElementById("servers-grid");
    if (!grid) return;

    if (!servers.length) {
        grid.innerHTML = `<div class="empty-state">No servers registered yet. Start the Monitoring Agent to begin receiving metrics.</div>`;
        return;
    }

    grid.innerHTML = servers
        .map((server) => {
            const m = server.latestMetric;
            const isOnline = server.status === "ONLINE";
            const isSelected = server.id === selectedServerId;

            const cpu = m ? m.cpuUsage : null;
            const ram = m ? m.memoryUsage : null;
            const disk = m ? m.diskUsage : null;
            const latency = m && m.networkLatency != null ? `${Number(m.networkLatency).toFixed(1)} ms` : "Unavailable";
            const uptime = m ? formatUptime(m.uptimeSeconds) : "--";

            return `
            <article class="server-card ${isSelected ? "selected" : ""}">
                <div class="server-card-header">
                    <div>
                        <div class="server-title">${escapeHtml(server.name)}</div>
                        <div class="server-meta">${escapeHtml(server.hostname)} ${server.ipAddress ? `(${escapeHtml(server.ipAddress)})` : ""}</div>
                    </div>
                    <span class="badge ${isOnline ? "badge-online" : "badge-offline"}">
                        ${isOnline ? "ONLINE" : "OFFLINE"}
                    </span>
                </div>

                <div class="metrics-list">
                    <div class="metric-row">
                        <div class="metric-row-top">
                            <span class="metric-label">CPU</span>
                            <span>${formatNumber(cpu, "%")}</span>
                        </div>
                        <div class="progress-track">
                            <div class="progress-fill ${barClass(cpu, 80)}" style="width: ${Math.min(100, cpu ?? 0)}%"></div>
                        </div>
                    </div>
                    <div class="metric-row">
                        <div class="metric-row-top">
                            <span class="metric-label">RAM</span>
                            <span>${formatNumber(ram, "%")}</span>
                        </div>
                        <div class="progress-track">
                            <div class="progress-fill ${barClass(ram, 85)}" style="width: ${Math.min(100, ram ?? 0)}%"></div>
                        </div>
                    </div>
                    <div class="metric-row">
                        <div class="metric-row-top">
                            <span class="metric-label">Disk</span>
                            <span>${formatNumber(disk, "%")}</span>
                        </div>
                        <div class="progress-track">
                            <div class="progress-fill ${barClass(disk, 90)}" style="width: ${Math.min(100, disk ?? 0)}%"></div>
                        </div>
                    </div>
                    <div class="metric-row-top">
                        <span class="metric-label">Network Latency</span>
                        <span>${escapeHtml(latency)}</span>
                    </div>
                    <div class="metric-row-top">
                        <span class="metric-label">Uptime</span>
                        <span>${escapeHtml(uptime)}</span>
                    </div>
                </div>

                <div class="server-footer">
                    <span title="${escapeHtml(server.lastSeen || "")}">Last seen: ${escapeHtml(formatRelativeTime(server.lastSeen))}</span>
                    <button type="button" class="btn-history" data-server-id="${server.id}">View History</button>
                </div>
            </article>
            `;
        })
        .join("");
}

function renderAlerts(alerts) {
    const tbody = document.getElementById("alerts-tbody");
    if (!tbody) return;

    if (!alerts.length) {
        tbody.innerHTML = `<tr><td colspan="8" class="empty-cell">No ${alertFilter === "ALL" ? "" : alertFilter.toLowerCase() + " "}alerts.</td></tr>`;
        return;
    }

    tbody.innerHTML = alerts
        .map((a) => {
            const sevClass = a.severity === "CRITICAL" ? "badge-critical" : "badge-warning";
            const statusClass = a.status === "ACTIVE" ? "badge-offline" : "badge-resolved";
            const currentText = a.currentValue != null
                ? (a.metricType === "NETWORK_LATENCY" ? `${a.currentValue.toFixed(1)} ms` : `${a.currentValue.toFixed(1)}%`)
                : "N/A";
            const thresholdText = a.thresholdValue != null
                ? (a.metricType === "HEARTBEAT" ? `${a.thresholdValue}s` : (a.metricType === "NETWORK_LATENCY" ? `${a.thresholdValue} ms` : `${a.thresholdValue}%`))
                : "--";

            return `
            <tr>
                <td><span class="badge ${sevClass}">${escapeHtml(a.severity)}</span></td>
                <td>${escapeHtml(a.serverName)}</td>
                <td>${escapeHtml(a.metricType)}</td>
                <td>${escapeHtml(currentText)}</td>
                <td>${escapeHtml(thresholdText)}</td>
                <td title="${escapeHtml(a.createdAt)}">${escapeHtml(formatRelativeTime(a.createdAt))}</td>
                <td><span class="badge ${statusClass}">${escapeHtml(a.status)}</span></td>
                <td>${escapeHtml(a.message)}</td>
            </tr>
            `;
        })
        .join("");
}

function renderHistoryChart(history) {
    const container = document.getElementById("chart-container");
    const emptyEl = document.getElementById("chart-empty");
    const canvas = document.getElementById("metrics-chart");
    if (!container || !emptyEl || !canvas) return;

    if (!history || !history.length) {
        container.classList.add("hidden");
        emptyEl.classList.remove("hidden");
        return;
    }

    container.classList.remove("hidden");
    emptyEl.classList.add("hidden");

    if (typeof Chart === "undefined") {
        emptyEl.classList.remove("hidden");
        emptyEl.textContent = "Chart.js library unavailable; check network connection.";
        return;
    }

    const chronological = [...history].reverse();
    const labels = chronological.map((m) => new Date(m.recordedAt).toLocaleTimeString());
    const cpuData = chronological.map((m) => m.cpuUsage);
    const ramData = chronological.map((m) => m.memoryUsage);
    const diskData = chronological.map((m) => m.diskUsage);

    if (metricsChart) {
        metricsChart.data.labels = labels;
        metricsChart.data.datasets[0].data = cpuData;
        metricsChart.data.datasets[1].data = ramData;
        metricsChart.data.datasets[2].data = diskData;
        metricsChart.update("none");
        return;
    }

    metricsChart = new Chart(canvas, {
        type: "line",
        data: {
            labels,
            datasets: [
                {
                    label: "CPU %",
                    data: cpuData,
                    borderColor: "#38bdf8",
                    backgroundColor: "rgba(56, 189, 248, 0.15)",
                    tension: 0.25
                },
                {
                    label: "RAM %",
                    data: ramData,
                    borderColor: "#22c55e",
                    backgroundColor: "rgba(34, 197, 94, 0.15)",
                    tension: 0.25
                },
                {
                    label: "Disk %",
                    data: diskData,
                    borderColor: "#f59e0b",
                    backgroundColor: "rgba(245, 158, 11, 0.15)",
                    tension: 0.25
                }
            ]
        },
        options: {
            responsive: true,
            maintainAspectRatio: false,
            scales: {
                y: {
                    min: 0,
                    max: 100,
                    ticks: { color: "#94a3b8" },
                    grid: { color: "rgba(51, 65, 85, 0.6)" }
                },
                x: {
                    ticks: { color: "#94a3b8", maxRotation: 0, autoSkip: true },
                    grid: { color: "rgba(51, 65, 85, 0.4)" }
                }
            },
            plugins: {
                legend: {
                    labels: { color: "#f8fafc" }
                }
            }
        }
    });
}

async function refreshDashboard() {
    try {
        const alertQuery = alertFilter === "ALL" ? "/alerts" : `/alerts?status=${alertFilter}`;
        const [health, summary, servers, alerts] = await Promise.all([
            fetchJson("/health"),
            fetchJson("/dashboard/summary"),
            fetchJson("/servers"),
            fetchJson(alertQuery)
        ]);

        setBackendStatus(true, health.status || "UP");
        showError("");
        renderSummary(summary);
        renderServerSelector(servers);
        renderServers(servers);
        renderAlerts(alerts);

        if (selectedServerId != null) {
            const history = await fetchJson(`/servers/${selectedServerId}/metrics?limit=30`);
            renderHistoryChart(history);
        } else {
            renderHistoryChart([]);
        }

        const lastUpdated = document.getElementById("last-updated");
        if (lastUpdated) {
            lastUpdated.textContent = `Last sync: ${new Date().toLocaleTimeString()}`;
        }
    } catch (error) {
        console.warn("Dashboard refresh failed:", error);
        setBackendStatus(false, "Unreachable");
        showError("Unable to load data from SMAS backend (http://localhost:8080/api). Ensure the backend is running.");
    }
}

document.addEventListener("DOMContentLoaded", () => {
    document.getElementById("refresh-btn")?.addEventListener("click", refreshDashboard);

    document.getElementById("server-select")?.addEventListener("change", (event) => {
        const value = Number(event.target.value);
        selectedServerId = Number.isFinite(value) && value > 0 ? value : null;
        refreshDashboard();
    });

    document.getElementById("servers-grid")?.addEventListener("click", (event) => {
        const btn = event.target.closest(".btn-history");
        if (!btn) return;
        selectedServerId = Number(btn.dataset.serverId);
        refreshDashboard();
    });

    document.querySelectorAll("[data-alert-filter]").forEach((btn) => {
        btn.addEventListener("click", () => {
            document.querySelectorAll("[data-alert-filter]").forEach((b) => b.classList.remove("active"));
            btn.classList.add("active");
            alertFilter = btn.dataset.alertFilter;
            refreshDashboard();
        });
    });

    refreshDashboard();
    setInterval(refreshDashboard, REFRESH_INTERVAL_MS);
});
