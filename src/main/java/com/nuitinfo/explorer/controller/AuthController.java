package com.nuitinfo.explorer.controller;

import com.nuitinfo.explorer.dto.AuthDtos.LoginRequest;
import com.nuitinfo.explorer.dto.AuthDtos.LoginResponse;
import com.nuitinfo.explorer.dto.AuthDtos.RegisterRequest;
import com.nuitinfo.explorer.dto.AuthDtos.UserProfileDto;
import com.nuitinfo.explorer.security.UserPrincipal;
import com.nuitinfo.explorer.service.AuditLogService;
import com.nuitinfo.explorer.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;
    private final AuditLogService auditLogService;

    public AuthController(AuthService authService, AuditLogService auditLogService) {
        this.authService = authService;
        this.auditLogService = auditLogService;
    }

    @PostMapping("/login")
    public LoginResponse login(@Valid @RequestBody LoginRequest request) {
        return authService.login(request);
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public LoginResponse register(@Valid @RequestBody RegisterRequest request) {
        return authService.register(request);
    }

    @GetMapping("/me")
    public UserProfileDto me(@AuthenticationPrincipal UserPrincipal principal) {
        return authService.toProfileDto(principal);
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(@AuthenticationPrincipal UserPrincipal principal) {
        if (principal != null) {
            auditLogService.log("LOGOUT", "User", principal.getId().toString(), null);
        }
        return ResponseEntity.noContent().build();
    }
}
