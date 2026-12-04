package com.nuitinfo.explorer.controller;

import com.nuitinfo.explorer.dto.OperationsDtos.ConsumeResourceRequest;
import com.nuitinfo.explorer.dto.OperationsDtos.ResourceItemDto;
import com.nuitinfo.explorer.service.ResourceService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/resources")
public class ResourceController {

    private final ResourceService resourceService;

    public ResourceController(ResourceService resourceService) {
        this.resourceService = resourceService;
    }

    @GetMapping
    public List<ResourceItemDto> listResources() {
        return resourceService.listResources();
    }

    @PostMapping("/{id}/consume")
    @PreAuthorize("hasAnyRole('EXPLORER', 'ADMIN')")
    public ResourceItemDto consumeResource(
            @PathVariable UUID id,
            @Valid @RequestBody ConsumeResourceRequest request) {
        return resourceService.consumeResource(id, request.delta());
    }
}
