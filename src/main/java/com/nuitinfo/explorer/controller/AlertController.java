package com.nuitinfo.explorer.controller;

import com.nuitinfo.explorer.domain.enums.AlertSeverity;
import com.nuitinfo.explorer.domain.enums.AlertType;
import com.nuitinfo.explorer.domain.enums.AlertWorkflowStatus;
import com.nuitinfo.explorer.dto.AlertDtos.AlertDto;
import com.nuitinfo.explorer.dto.AlertDtos.AlertRuleDto;
import com.nuitinfo.explorer.dto.AlertDtos.CreateAlertRequest;
import com.nuitinfo.explorer.service.AlertService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/alerts")
public class AlertController {

    private final AlertService alertService;

    public AlertController(AlertService alertService) {
        this.alertService = alertService;
    }

    @GetMapping
    public List<AlertDto> listAlerts(
            @RequestParam(required = false) AlertSeverity severity,
            @RequestParam(required = false) AlertWorkflowStatus status,
            @RequestParam(required = false) AlertType type) {
        return alertService.listAlerts(severity, status, type);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('EXPLORER', 'ADMIN')")
    public AlertDto triggerAlert(@Valid @RequestBody CreateAlertRequest request) {
        return alertService.triggerAlert(request);
    }

    @PatchMapping("/{id}/acknowledge")
    public AlertDto acknowledgeAlert(@PathVariable UUID id) {
        return alertService.acknowledgeAlert(id);
    }

    @PatchMapping("/{id}/resolve")
    public AlertDto resolveAlert(@PathVariable UUID id) {
        return alertService.resolveAlert(id);
    }

    @GetMapping("/rules")
    public List<AlertRuleDto> getRules() {
        return alertService.getRules();
    }
}
