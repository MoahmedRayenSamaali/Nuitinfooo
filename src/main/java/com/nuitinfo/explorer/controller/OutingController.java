package com.nuitinfo.explorer.controller;

import com.nuitinfo.explorer.dto.OperationsDtos.CreateOutingRequest;
import com.nuitinfo.explorer.dto.OperationsDtos.OutingDto;
import com.nuitinfo.explorer.service.OutingService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/outings")
public class OutingController {

    private final OutingService outingService;

    public OutingController(OutingService outingService) {
        this.outingService = outingService;
    }

    @GetMapping
    public List<OutingDto> listOutings() {
        return outingService.listOutings();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('EXPLORER', 'ADMIN')")
    public OutingDto saveOuting(@Valid @RequestBody CreateOutingRequest request) {
        return outingService.saveOuting(request);
    }

    @PostMapping("/{id}/start")
    @PreAuthorize("hasAnyRole('EXPLORER', 'ADMIN')")
    public OutingDto startOuting(@PathVariable UUID id) {
        return outingService.startOuting(id);
    }
}
