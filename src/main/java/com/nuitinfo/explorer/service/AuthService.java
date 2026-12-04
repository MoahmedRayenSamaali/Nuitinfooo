package com.nuitinfo.explorer.service;

import com.nuitinfo.explorer.domain.entity.UserEntity;
import com.nuitinfo.explorer.domain.enums.UserRole;
import com.nuitinfo.explorer.dto.AuthDtos.LoginRequest;
import com.nuitinfo.explorer.dto.AuthDtos.LoginResponse;
import com.nuitinfo.explorer.dto.AuthDtos.RegisterRequest;
import com.nuitinfo.explorer.dto.AuthDtos.UserProfileDto;
import com.nuitinfo.explorer.exception.BusinessConflictException;
import com.nuitinfo.explorer.repository.UserRepository;
import com.nuitinfo.explorer.security.JwtService;
import com.nuitinfo.explorer.security.UserPrincipal;
import java.util.Locale;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final AuditLogService auditLogService;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public AuthService(AuthenticationManager authenticationManager,
                       JwtService jwtService,
                       AuditLogService auditLogService,
                       UserRepository userRepository,
                       PasswordEncoder passwordEncoder) {
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
        this.auditLogService = auditLogService;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    public LoginResponse login(LoginRequest request) {
        try {
            Authentication authentication = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(request.email(), request.password()));
            UserPrincipal principal = (UserPrincipal) authentication.getPrincipal();
            String token = jwtService.generateToken(principal);
            auditLogService.logAnonymous(principal.getEmail(), "LOGIN_SUCCESS", "role=" + principal.getRole());
            return new LoginResponse(token, toProfileDto(principal));
        } catch (BadCredentialsException ex) {
            auditLogService.logAnonymous(request.email(), "LOGIN_FAILED", "Invalid credentials");
            throw ex;
        }
    }

    @Transactional
    public LoginResponse register(RegisterRequest request) {
        String normalizedEmail = request.email().trim().toLowerCase(Locale.ROOT);
        if (userRepository.findByEmailIgnoreCase(normalizedEmail).isPresent()) {
            throw new BusinessConflictException("Cet email est déjà utilisé");
        }

        String displayName = request.displayName().trim();
        UserEntity user = new UserEntity();
        user.setEmail(normalizedEmail);
        user.setName(displayName);
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setRole(UserRole.EXPLORER);
        user.setInitials(computeInitials(displayName));
        user.setSimulated(false);
        user.setActive(true);

        UserEntity saved = userRepository.save(user);
        UserPrincipal principal = new UserPrincipal(saved);
        String token = jwtService.generateToken(principal);
        auditLogService.logAnonymous(saved.getEmail(), "REGISTER_SUCCESS", "role=EXPLORER");
        return new LoginResponse(token, toProfileDto(principal));
    }

    private String computeInitials(String displayName) {
        String[] parts = displayName.trim().split("\\s+");
        StringBuilder sb = new StringBuilder();
        for (String part : parts) {
            if (!part.isEmpty() && sb.length() < 4) {
                sb.append(Character.toUpperCase(part.charAt(0)));
            }
        }
        return sb.isEmpty() ? "EX" : sb.toString();
    }

    public UserProfileDto toProfileDto(UserPrincipal principal) {
        return new UserProfileDto(
                principal.getId(),
                principal.getName(),
                principal.getEmail(),
                principal.getRole(),
                principal.getInitials(),
                principal.isSimulated()
        );
    }
}
