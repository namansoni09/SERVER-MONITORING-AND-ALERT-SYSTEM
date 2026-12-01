package com.smas.backend.config;

import com.smas.backend.security.AgentApiKeyInterceptor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Configures CORS for the static dashboard and API-key protection on agent endpoints.
 */
@Configuration
public class WebConfig implements WebMvcConfigurer {

    private final AgentApiKeyInterceptor agentApiKeyInterceptor;

    public WebConfig(AgentApiKeyInterceptor agentApiKeyInterceptor) {
        this.agentApiKeyInterceptor = agentApiKeyInterceptor;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(agentApiKeyInterceptor)
                .addPathPatterns("/api/servers/register", "/api/metrics");
    }

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/api/**")
                .allowedOrigins("*")
                .allowedMethods("GET", "POST", "PUT", "DELETE", "OPTIONS")
                .allowedHeaders("*");
    }
}
