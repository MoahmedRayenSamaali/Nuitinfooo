package com.nuitinfo.explorer.controller;

import com.nuitinfo.explorer.dto.SyncDtos.SyncRequest;
import com.nuitinfo.explorer.dto.SyncDtos.SyncResponse;
import com.nuitinfo.explorer.security.UserPrincipal;
import com.nuitinfo.explorer.service.SyncService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/sync")
public class SyncController {

    private final SyncService syncService;

    public SyncController(SyncService syncService) {
        this.syncService = syncService;
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('EXPLORER', 'ADMIN')")
    public SyncResponse sync(
            @Valid @RequestBody SyncRequest request,
            @AuthenticationPrincipal UserPrincipal principal) {
        String actorName = principal != null ? principal.getName() : "Explorateur";
        return syncService.processQueue(request, actorName);
    }
}
