package com.smas.agent.client;

import com.smas.agent.model.MetricSnapshot;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Resilient HTTP/JSON client that registers the server and sends metric snapshots
 * to the SMAS Spring Boot backend without crashing when the backend is unavailable.
 */
public class BackendClient {

    private static final Logger log = LoggerFactory.getLogger(BackendClient.class);

    private final String backendUrl;
    private final String apiKey;
    private final HttpClient httpClient;

    public BackendClient(String backendUrl, String apiKey) {
        this.backendUrl = backendUrl;
        this.apiKey = apiKey;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(5))
                .build();
    }

    /**
     * Registers or refreshes this server in the backend. Returns true on 2xx response.
     */
    public boolean registerServer(MetricSnapshot snapshot) {
        String payload = String.format(
                "{\"serverName\":\"%s\",\"hostname\":\"%s\",\"ipAddress\":\"%s\"}",
                escapeJson(snapshot.serverName()),
                escapeJson(snapshot.hostname()),
                escapeJson(snapshot.ipAddress()));
        return postJson("/api/servers/register", payload, "server registration");
    }

    /**
     * Sends a collected metric snapshot to the backend. Returns true on 2xx response.
     */
    public boolean sendMetrics(MetricSnapshot snapshot) {
        return postJson("/api/metrics", snapshot.toJson(), "metrics ingestion");
    }

    private boolean postJson(String path, String jsonBody, String operationName) {
        if (backendUrl == null || backendUrl.isBlank()) {
            log.warn("SMAS_BACKEND_URL is blank; skipping {}.", operationName);
            return false;
        }

        HttpRequest.Builder builder = HttpRequest.newBuilder()
                .uri(URI.create(backendUrl + path))
                .timeout(Duration.ofSeconds(5))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(jsonBody));

        if (apiKey != null && !apiKey.isBlank()) {
            builder.header("X-API-Key", apiKey);
        }

        try {
            HttpResponse<String> response = httpClient.send(builder.build(), HttpResponse.BodyHandlers.ofString());
            int status = response.statusCode();
            if (status >= 200 && status < 300) {
                log.debug("Backend {} succeeded with HTTP {}.", operationName, status);
                return true;
            }
            log.warn("Backend {} failed with HTTP {}: {}", operationName, status, response.body());
            return false;
        } catch (IOException | IllegalArgumentException ex) {
            String detail = ex.getMessage() != null && !ex.getMessage().isBlank()
                    ? ex.getMessage()
                    : ex.getClass().getSimpleName();
            log.warn("Unable to reach backend at {}{} during {}: {}", backendUrl, path, operationName, detail);
            return false;
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            log.warn("Interrupted during backend {}.", operationName);
            return false;
        }
    }

    private static String escapeJson(String value) {
        if (value == null) {
            return "";
        }
        return value
                .replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\r", "\\r")
                .replace("\n", "\\n");
    }
}
