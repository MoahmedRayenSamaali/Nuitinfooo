package com.nuitinfo.explorer.controller;

import com.nuitinfo.explorer.dto.OperationsDtos.PushRobotTelemetryRequest;
import com.nuitinfo.explorer.dto.OperationsDtos.RobotStatusDto;
import com.nuitinfo.explorer.dto.OperationsDtos.RobotTelemetryDto;
import com.nuitinfo.explorer.service.RobotService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/robots")
public class RobotController {

    private final RobotService robotService;

    public RobotController(RobotService robotService) {
        this.robotService = robotService;
    }

    @GetMapping
    public List<RobotStatusDto> listRobots() {
        return robotService.listRobots();
    }

    @GetMapping("/telemetry")
    public List<RobotTelemetryDto> listTelemetry(
            @RequestParam(required = false) String robotName,
            @RequestParam(required = false) Integer limit) {
        return robotService.listTelemetry(robotName, limit);
    }

    @GetMapping("/{name}/telemetry")
    public List<RobotTelemetryDto> listRobotTelemetry(
            @PathVariable String name,
            @RequestParam(required = false) Integer limit) {
        return robotService.listTelemetry(name, limit);
    }

    @PostMapping("/{name}/telemetry")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('EXPLORER', 'ADMIN')")
    public RobotTelemetryDto pushTelemetry(
            @PathVariable String name,
            @Valid @RequestBody PushRobotTelemetryRequest request) {
        return robotService.pushTelemetry(name, request);
    }

    @PostMapping("/QrX16/assist")
    @PreAuthorize("hasAnyRole('EXPLORER', 'ADMIN')")
    public RobotStatusDto requestQrx16Assistance() {
        return robotService.requestQrx16Assistance();
    }
}
