package com.nuitinfo.explorer.controller;

import com.nuitinfo.explorer.dto.TelemetryDtos.CreateVigilanceScoreRequest;
import com.nuitinfo.explorer.dto.TelemetryDtos.VigilanceScoreDto;
import com.nuitinfo.explorer.service.VigilanceService;
import jakarta.validation.Valid;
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
@RequestMapping("/api/vigilance")
public class VigilanceController {

    private final VigilanceService vigilanceService;

    public VigilanceController(VigilanceService vigilanceService) {
        this.vigilanceService = vigilanceService;
    }

    @GetMapping
    public List<VigilanceScoreDto> listScores(@RequestParam(required = false) Integer limit) {
        return vigilanceService.listScores(limit);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('EXPLORER', 'ADMIN')")
    public VigilanceScoreDto pushScore(@Valid @RequestBody CreateVigilanceScoreRequest request) {
        return vigilanceService.pushScore(request);
    }
}
