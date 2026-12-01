package com.smas.backend.controller;

import com.smas.backend.dto.MetricResponse;
import com.smas.backend.dto.ServerRegistrationRequest;
import com.smas.backend.dto.ServerResponse;
import com.smas.backend.service.ServerService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST endpoints for registering servers and querying server inventory and metric history.
 */
@RestController
@RequestMapping("/api/servers")
public class ServerController {

    private final ServerService serverService;

    public ServerController(ServerService serverService) {
        this.serverService = serverService;
    }

    @PostMapping("/register")
    public ResponseEntity<ServerResponse> registerServer(@Valid @RequestBody ServerRegistrationRequest request) {
        return ResponseEntity.ok(serverService.registerServer(request));
    }

    @GetMapping
    public List<ServerResponse> listServers() {
        return serverService.getAllServers();
    }

    @GetMapping("/{id}")
    public ServerResponse getServer(@PathVariable Long id) {
        return serverService.getServerById(id);
    }

    @GetMapping("/{id}/metrics")
    public List<MetricResponse> getServerMetrics(
            @PathVariable Long id,
            @RequestParam(defaultValue = "30") int limit) {
        return serverService.getServerMetrics(id, limit);
    }
}
