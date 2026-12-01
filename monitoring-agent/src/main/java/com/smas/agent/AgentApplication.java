package com.smas.agent;

import com.smas.agent.client.BackendClient;
import com.smas.agent.collector.SystemMetricsCollector;
import com.smas.agent.config.AgentConfig;
import com.smas.agent.model.MetricSnapshot;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Entry point for the Server Monitoring & Alert System (SMAS) Java Monitoring Agent.
 */
public class AgentApplication {

    private static final Logger log = LoggerFactory.getLogger(AgentApplication.class);

    public static void main(String[] args) throws InterruptedException {
        AgentConfig config = AgentConfig.load();
        SystemMetricsCollector collector = new SystemMetricsCollector(
                config.getServerName(),
                config.getLatencyHost(),
                config.getLatencyPort(),
                config.getLatencyTimeoutMs());
        BackendClient backendClient = new BackendClient(config.getBackendUrl(), config.getApiKey());

        int samples = parseSampleLimit(args);
        boolean consoleOnly = hasFlag(args, "--console-only");

        log.info(
                "SMAS Monitoring Agent starting: server='{}', backend='{}', interval={}s, consoleOnly={}.",
                config.getServerName(),
                config.getBackendUrl(),
                config.getPollIntervalSeconds(),
                consoleOnly);

        // Allow CPU tick delta to accumulate before first sample.
        Thread.sleep(1000L);

        boolean registered = false;
        int count = 0;

        while (samples <= 0 || count < samples) {
            try {
                MetricSnapshot snapshot = collector.collect();
                log.info(
                        "Metrics collected [server={}]: cpu={}%, ram={}%, disk={}%, latency={}ms, uptime={}s",
                        snapshot.serverName(),
                        snapshot.cpuUsage(),
                        snapshot.memoryUsage(),
                        snapshot.diskUsage(),
                        snapshot.networkLatency(),
                        snapshot.uptimeSeconds());

                if (!consoleOnly) {
                    if (!registered) {
                        registered = backendClient.registerServer(snapshot);
                    }
                    boolean sent = backendClient.sendMetrics(snapshot);
                    if (sent) {
                        registered = true;
                        log.info("Metrics delivered to backend at {}.", config.getBackendUrl());
                    } else {
                        log.warn("Metrics delivery failed; will retry on next poll in {}s.", config.getPollIntervalSeconds());
                    }
                }
            } catch (Exception ex) {
                log.error("Unexpected error in agent polling cycle; continuing.", ex);
            }

            count++;
            if (samples > 0 && count >= samples) {
                break;
            }
            Thread.sleep(config.getPollIntervalSeconds() * 1000L);
        }
    }

    private static boolean hasFlag(String[] args, String flag) {
        if (args == null) {
            return false;
        }
        for (String arg : args) {
            if (flag.equals(arg)) {
                return true;
            }
        }
        return false;
    }

    private static int parseSampleLimit(String[] args) {
        if (args == null) {
            return 0;
        }
        for (int i = 0; i < args.length; i++) {
            if (args[i].startsWith("--samples=")) {
                try {
                    return Integer.parseInt(args[i].substring("--samples=".length()));
                } catch (NumberFormatException ignored) {
                    return 0;
                }
            }
            if ("--samples".equals(args[i]) && i + 1 < args.length) {
                try {
                    return Integer.parseInt(args[i + 1]);
                } catch (NumberFormatException ignored) {
                    return 0;
                }
            }
        }
        return 0;
    }

    public static String getStatusMessage() {
        return "SMAS Monitoring Agent Ready";
    }
}
