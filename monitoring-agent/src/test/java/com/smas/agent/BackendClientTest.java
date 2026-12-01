package com.smas.agent;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.smas.agent.client.BackendClient;
import com.smas.agent.model.MetricSnapshot;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;

class BackendClientTest {

    @Test
    void sendsRegisterAndMetricsWithApiKeyHeader() throws IOException {
        AtomicReference<String> receivedPath = new AtomicReference<>();
        AtomicReference<String> receivedApiKey = new AtomicReference<>();
        AtomicReference<String> receivedBody = new AtomicReference<>();

        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/", exchange -> {
            receivedPath.set(exchange.getRequestURI().getPath());
            receivedApiKey.set(exchange.getRequestHeaders().getFirst("X-API-Key"));
            receivedBody.set(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            byte[] resp = "{\"status\":\"ok\"}".getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(201, resp.length);
            exchange.getResponseBody().write(resp);
            exchange.close();
        });
        server.start();

        try {
            int port = server.getAddress().getPort();
            BackendClient client = new BackendClient("http://127.0.0.1:" + port, "my-api-key");
            MetricSnapshot snapshot = new MetricSnapshot(
                    "SERVER-01",
                    "host-01",
                    "127.0.0.1",
                    "Windows 11",
                    25.5,
                    16_000_000_000L,
                    8_000_000_000L,
                    50.0,
                    500_000_000_000L,
                    250_000_000_000L,
                    50.0,
                    true,
                    14.2,
                    1200L,
                    Instant.now());

            assertTrue(client.registerServer(snapshot));
            assertEquals("/api/servers/register", receivedPath.get());
            assertEquals("my-api-key", receivedApiKey.get());
            assertTrue(receivedBody.get().contains("SERVER-01"));

            assertTrue(client.sendMetrics(snapshot));
            assertEquals("/api/metrics", receivedPath.get());
            assertEquals("my-api-key", receivedApiKey.get());
            assertTrue(receivedBody.get().contains("\"cpuUsage\":25.50"));
        } finally {
            server.stop(0);
        }
    }

    @Test
    void returnsFalseGracefullyWhenBackendIsUnavailable() {
        BackendClient client = new BackendClient("http://127.0.0.1:59999", "my-api-key");
        MetricSnapshot snapshot = new MetricSnapshot(
                "SERVER-01",
                "host-01",
                "127.0.0.1",
                "Windows 11",
                10.0,
                1000L,
                500L,
                50.0,
                1000L,
                500L,
                50.0,
                false,
                null,
                60L,
                Instant.now());

        assertFalse(client.registerServer(snapshot));
        assertFalse(client.sendMetrics(snapshot));
    }
}
