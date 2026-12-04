package com.nuitinfo.explorer.controller;

import com.nuitinfo.explorer.dto.TelemetryDtos.CreateHealthMeasurementRequest;
import com.nuitinfo.explorer.dto.TelemetryDtos.HealthMeasurementDto;
import com.nuitinfo.explorer.service.HealthService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/health/measurements")
public class HealthController {

    private final HealthService healthService;

    public HealthController(HealthService healthService) {
        this.healthService = healthService;
    }

    @GetMapping
    public List<HealthMeasurementDto> listMeasurements() {
        return healthService.listMeasurements();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('EXPLORER', 'ADMIN')")
    public HealthMeasurementDto addMeasurement(@Valid @RequestBody CreateHealthMeasurementRequest request) {
        return healthService.addMeasurement(request);
    }
}
