package com.smas.backend.controller;

import com.smas.backend.dto.MetricIngestRequest;
import com.smas.backend.dto.MetricResponse;
import com.smas.backend.service.ServerService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST endpoint for ingesting periodic metric snapshots from monitoring agents.
 */
@RestController
@RequestMapping("/api/metrics")
public class MetricController {

    private final ServerService serverService;

    public MetricController(ServerService serverService) {
        this.serverService = serverService;
    }

    @PostMapping
    public ResponseEntity<MetricResponse> ingestMetric(@Valid @RequestBody MetricIngestRequest request) {
        MetricResponse saved = serverService.recordMetric(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(saved);
    }
}
