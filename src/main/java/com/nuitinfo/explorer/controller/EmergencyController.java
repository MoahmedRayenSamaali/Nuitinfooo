package com.nuitinfo.explorer.controller;

import com.nuitinfo.explorer.dto.OperationsDtos.AcknowledgeSosRequest;
import com.nuitinfo.explorer.dto.OperationsDtos.ActivateSosRequest;
import com.nuitinfo.explorer.dto.OperationsDtos.EmergencyEventDto;
import com.nuitinfo.explorer.security.UserPrincipal;
import com.nuitinfo.explorer.service.EmergencyService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/emergencies/sos")
public class EmergencyController {

    private final EmergencyService emergencyService;

    public EmergencyController(EmergencyService emergencyService) {
        this.emergencyService = emergencyService;
    }

    @GetMapping
    public List<EmergencyEventDto> listSos() {
        return emergencyService.listSos();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('EXPLORER', 'ADMIN')")
    public EmergencyEventDto activateSos(@Valid @RequestBody ActivateSosRequest request) {
        return emergencyService.activateSos(request);
    }

    @PatchMapping("/{id}/acknowledge")
    @PreAuthorize("hasAnyRole('REMOTE_OPERATOR', 'ADMIN')")
    public EmergencyEventDto acknowledgeSos(
            @PathVariable UUID id,
            @RequestBody(required = false) AcknowledgeSosRequest request,
            @AuthenticationPrincipal UserPrincipal principal) {
        String ackBy = (request != null && request.acknowledgedBy() != null)
                ? request.acknowledgedBy()
                : (principal != null ? principal.getName() : "QG Star Command");
        return emergencyService.acknowledgeSos(id, ackBy);
    }
}
