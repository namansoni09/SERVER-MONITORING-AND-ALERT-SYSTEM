package com.smas.backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Request payload sent by a monitoring agent to register or refresh a server.
 */
public record ServerRegistrationRequest(
        @NotBlank(message = "serverName is required")
        @Size(max = 100, message = "serverName must be at most 100 characters")
        String serverName,

        @NotBlank(message = "hostname is required")
        @Size(max = 255, message = "hostname must be at most 255 characters")
        String hostname,

        @Size(max = 45, message = "ipAddress must be at most 45 characters")
        String ipAddress) {
}
