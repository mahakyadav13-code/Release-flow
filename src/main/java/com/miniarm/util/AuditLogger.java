package com.miniarm.util;

import com.miniarm.model.AuditLog;
import com.miniarm.model.Organization;
import com.miniarm.model.User;
import com.miniarm.model.enums.AuditAction;
import com.miniarm.repository.AuditRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

/**
 * Central audit-logging utility. Service-layer code calls into this rather than
 * touching the repository directly. Writes use {@link Propagation#REQUIRES_NEW}
 * so an audit entry survives even if the surrounding business transaction rolls back.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AuditLogger {

    private final AuditRepository auditRepository;

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void log(AuditAction action,
                    Organization org,
                    User actor,
                    String targetType,
                    UUID targetId,
                    String metadata,
                    String ipAddress) {
        try {
            AuditLog entry = AuditLog.builder()
                    .action(action)
                    .organization(org)
                    .user(actor)
                    .targetType(targetType)
                    .targetId(targetId)
                    .metadata(metadata)
                    .ipAddress(ipAddress)
                    .build();
            auditRepository.save(entry);
        } catch (Exception ex) {
            // Audit failures must never break the caller. Log and swallow.
            log.warn("Audit log write failed for action={} target={}/{}: {}",
                    action, targetType, targetId, ex.getMessage());
        }
    }

    public void log(AuditAction action, Organization org, User actor, String targetType, UUID targetId) {
        log(action, org, actor, targetType, targetId, null, null);
    }
}
