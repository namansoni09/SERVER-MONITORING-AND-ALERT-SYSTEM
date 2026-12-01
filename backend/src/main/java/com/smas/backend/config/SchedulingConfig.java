package com.smas.backend.config;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Enables Spring scheduled tasks unless explicitly disabled (e.g. in isolated unit tests).
 */
@Configuration
@EnableScheduling
@ConditionalOnProperty(name = "smas.scheduling.enabled", havingValue = "true", matchIfMissing = true)
public class SchedulingConfig {
}
