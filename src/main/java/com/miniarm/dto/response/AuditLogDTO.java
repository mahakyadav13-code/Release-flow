package com.miniarm.dto.response;

import com.miniarm.model.enums.AuditAction;

import java.time.Instant;
import java.util.UUID;

/** Public projection of {@code AuditLog}. */
public record AuditLogDTO(
        UUID id,
        AuditAction action,
        String targetType,
        UUID targetId,
        String metadata,
        String ipAddress,
        UUID organizationId,
        UUID userId,
        Instant createdAt
) {}
