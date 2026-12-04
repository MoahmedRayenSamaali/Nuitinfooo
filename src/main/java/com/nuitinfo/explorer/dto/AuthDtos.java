package com.nuitinfo.explorer.dto;

import com.nuitinfo.explorer.domain.enums.UserRole;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.UUID;

public final class AuthDtos {

    private AuthDtos() {}

    public record LoginRequest(
            @NotBlank @Email String email,
            @NotBlank @Size(min = 4) String password
    ) {}

    public record RegisterRequest(
            @NotBlank @Email String email,
            @NotBlank @Size(min = 8) String password,
            @NotBlank @Size(max = 80) String displayName
    ) {
        public RegisterRequest {
            if (email != null) {
                email = email.trim();
            }
            if (displayName != null) {
                displayName = displayName.trim();
            }
        }
    }

    public record UserProfileDto(
            UUID id,
            String name,
            String email,
            UserRole role,
            String initials,
            boolean simulated
    ) {}

    public record LoginResponse(
            String token,
            UserProfileDto user
    ) {}
}
