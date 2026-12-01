package com.smas.backend.controller;

import com.smas.backend.dto.AlertResponse;
import com.smas.backend.model.AlertStatus;
import com.smas.backend.service.AlertService;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST endpoints for querying active and resolved alerts.
 */
@RestController
@RequestMapping("/api/alerts")
public class AlertController {

    private final AlertService alertService;

    public AlertController(AlertService alertService) {
        this.alertService = alertService;
    }

    @GetMapping
    public List<AlertResponse> getAlerts(@RequestParam(required = false) AlertStatus status) {
        return alertService.getAlerts(status);
    }
}
