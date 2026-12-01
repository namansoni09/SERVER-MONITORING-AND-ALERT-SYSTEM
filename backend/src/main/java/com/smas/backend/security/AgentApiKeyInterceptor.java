package com.smas.backend.security;

import jakarta.annotation.PostConstruct;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * Validates the X-API-Key header on agent ingestion endpoints when AGENT_API_KEY is configured.
 */
@Component
public class AgentApiKeyInterceptor implements HandlerInterceptor {

    private static final Logger log = LoggerFactory.getLogger(AgentApiKeyInterceptor.class);
    private static final String API_KEY_HEADER = "X-API-Key";

    @Value("${smas.agent.api-key:}")
    private String configuredApiKey;

    @PostConstruct
    void init() {
        if (configuredApiKey == null || configuredApiKey.isBlank()) {
            log.warn("AGENT_API_KEY is not set; agent ingestion endpoints are accepting unauthenticated local requests.");
        } else {
            log.info("Agent API-key authentication is enabled.");
        }
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
            throws IOException {
        if (HttpMethod.OPTIONS.matches(request.getMethod())) {
            return true;
        }
        if (configuredApiKey == null || configuredApiKey.isBlank()) {
            return true;
        }

        String provided = request.getHeader(API_KEY_HEADER);
        if (provided != null && MessageDigest.isEqual(
                configuredApiKey.getBytes(StandardCharsets.UTF_8),
                provided.getBytes(StandardCharsets.UTF_8))) {
            return true;
        }

        log.warn("Rejected unauthorized agent request to {} {}", request.getMethod(), request.getRequestURI());
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.getWriter().write("{\"status\":401,\"error\":\"Unauthorized\",\"message\":\"Invalid or missing X-API-Key\"}");
        return false;
    }
}
