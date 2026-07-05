package com.miniarm.util;

import com.miniarm.dto.response.AuditLogDTO;
import com.miniarm.model.AuditLog;

/** Stateless mapper from {@link AuditLog} entity to {@link AuditLogDTO}. */
public final class AuditMapper {

    private AuditMapper() {}

    public static AuditLogDTO toDto(AuditLog a) {
        if (a == null) return null;
        return new AuditLogDTO(
                a.getId(),
                a.getAction(),
                a.getTargetType(),
                a.getTargetId(),
                a.getMetadata(),
                a.getIpAddress(),
                a.getOrganization() != null ? a.getOrganization().getId() : null,
                a.getUser() != null ? a.getUser().getId() : null,
                a.getCreatedAt()
        );
    }
}
