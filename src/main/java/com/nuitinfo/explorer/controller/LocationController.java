package com.nuitinfo.explorer.controller;

import com.nuitinfo.explorer.dto.TelemetryDtos.GeoPositionDto;
import com.nuitinfo.explorer.dto.TelemetryDtos.PushGeoPositionRequest;
import com.nuitinfo.explorer.service.LocationService;
import jakarta.validation.Valid;
import java.time.Instant;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/locations")
public class LocationController {

    private final LocationService locationService;

    public LocationController(LocationService locationService) {
        this.locationService = locationService;
    }

    @GetMapping
    public List<GeoPositionDto> getLatestPositions() {
        return locationService.getLatestPositions();
    }

    @GetMapping("/history")
    public List<GeoPositionDto> getHistory(
            @RequestParam(required = false) Instant since,
            @RequestParam(required = false) String entityId) {
        return locationService.getHistory(since, entityId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('EXPLORER', 'ADMIN')")
    public GeoPositionDto pushPosition(@Valid @RequestBody PushGeoPositionRequest request) {
        return locationService.pushPosition(request);
    }
}
