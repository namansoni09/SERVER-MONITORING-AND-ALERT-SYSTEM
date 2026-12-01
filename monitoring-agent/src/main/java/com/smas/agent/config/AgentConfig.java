package com.smas.agent.config;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Loads non-secret defaults from agent.properties and overrides them with
 * environment variables (and optional local .env file if present).
 */
public class AgentConfig {

    private static final Logger log = LoggerFactory.getLogger(AgentConfig.class);

    private final String serverName;
    private final String backendUrl;
    private final int pollIntervalSeconds;
    private final String apiKey;
    private final String latencyHost;
    private final int latencyPort;
    private final int latencyTimeoutMs;

    public AgentConfig(
            String serverName,
            String backendUrl,
            int pollIntervalSeconds,
            String apiKey,
            String latencyHost,
            int latencyPort,
            int latencyTimeoutMs) {
        this.serverName = serverName;
        this.backendUrl = stripTrailingSlash(backendUrl);
        this.pollIntervalSeconds = Math.max(1, pollIntervalSeconds);
        this.apiKey = apiKey;
        this.latencyHost = latencyHost;
        this.latencyPort = latencyPort;
        this.latencyTimeoutMs = Math.max(200, latencyTimeoutMs);
    }

    public static AgentConfig load() {
        Properties props = new Properties();
        try (InputStream in = AgentConfig.class.getClassLoader().getResourceAsStream("agent.properties")) {
            if (in != null) {
                props.load(in);
            }
        } catch (IOException ex) {
            log.warn("Could not read agent.properties, falling back to defaults.", ex);
        }

        Properties dotEnv = loadOptionalDotEnv();

        String serverName = resolve("SMAS_AGENT_ID", dotEnv, props.getProperty("agent.server.id", "local-server-01"));
        String backendUrl = resolve("SMAS_BACKEND_URL", dotEnv, props.getProperty("agent.backend.url", "http://localhost:8080"));
        int pollSeconds = parseInt(
                resolve("SMAS_POLL_INTERVAL_SECONDS", dotEnv, props.getProperty("agent.poll.interval.seconds", "10")),
                10);
        String apiKey = resolve("SMAS_AGENT_API_KEY", dotEnv, "");
        String latencyHost = resolve("SMAS_LATENCY_HOST", dotEnv, props.getProperty("agent.latency.host", "8.8.8.8"));
        int latencyPort = parseInt(
                resolve("SMAS_LATENCY_PORT", dotEnv, props.getProperty("agent.latency.port", "53")),
                53);
        int latencyTimeoutMs = parseInt(
                resolve("SMAS_LATENCY_TIMEOUT_MS", dotEnv, props.getProperty("agent.latency.timeout.ms", "2000")),
                2000);

        return new AgentConfig(serverName, backendUrl, pollSeconds, apiKey, latencyHost, latencyPort, latencyTimeoutMs);
    }

    private static Properties loadOptionalDotEnv() {
        Properties envProps = new Properties();
        for (Path candidate : new Path[] {Path.of(".env"), Path.of("monitoring-agent/.env")}) {
            if (Files.isRegularFile(candidate)) {
                try (InputStream in = Files.newInputStream(candidate)) {
                    envProps.load(in);
                    break;
                } catch (IOException ex) {
                    log.warn("Failed reading optional {}: {}", candidate, ex.getMessage());
                }
            }
        }
        return envProps;
    }

    private static String resolve(String envKey, Properties dotEnv, String fallback) {
        String envVal = System.getenv(envKey);
        if (envVal != null && !envVal.isBlank()) {
            return envVal.trim();
        }
        String dotEnvVal = dotEnv.getProperty(envKey);
        if (dotEnvVal != null && !dotEnvVal.isBlank()) {
            return dotEnvVal.trim();
        }
        return fallback != null ? fallback.trim() : "";
    }

    private static int parseInt(String value, int fallback) {
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException ex) {
            return fallback;
        }
    }

    private static String stripTrailingSlash(String url) {
        if (url == null) {
            return "";
        }
        return url.endsWith("/") ? url.substring(0, url.length() - 1) : url;
    }

    public String getServerName() {
        return serverName;
    }

    public String getBackendUrl() {
        return backendUrl;
    }

    public int getPollIntervalSeconds() {
        return pollIntervalSeconds;
    }

    public String getApiKey() {
        return apiKey;
    }

    public String getLatencyHost() {
        return latencyHost;
    }

    public int getLatencyPort() {
        return latencyPort;
    }

    public int getLatencyTimeoutMs() {
        return latencyTimeoutMs;
    }
}
