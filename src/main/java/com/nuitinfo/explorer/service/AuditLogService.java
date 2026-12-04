package com.nuitinfo.explorer.service;

import com.nuitinfo.explorer.domain.entity.AuditLogEntity;
import com.nuitinfo.explorer.repository.AuditLogRepository;
import com.nuitinfo.explorer.security.UserPrincipal;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

@Service
public class AuditLogService {

    private final AuditLogRepository auditLogRepository;

    public AuditLogService(AuditLogRepository auditLogRepository) {
        this.auditLogRepository = auditLogRepository;
    }

    public void log(String action, String targetType, String targetId, String details) {
        AuditLogEntity entry = new AuditLogEntity();
        entry.setAction(action);
        entry.setTargetType(targetType);
        entry.setTargetId(targetId);
        entry.setDetails(details);

        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof UserPrincipal principal) {
            entry.setActorEmail(principal.getEmail());
            entry.setActorRole(principal.getRole().name());
        }
        auditLogRepository.save(entry);
    }

    public void logAnonymous(String email, String action, String details) {
        AuditLogEntity entry = new AuditLogEntity();
        entry.setActorEmail(email);
        entry.setAction(action);
        entry.setDetails(details);
        auditLogRepository.save(entry);
    }
}
