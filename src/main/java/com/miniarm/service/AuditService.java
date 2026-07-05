package com.miniarm.service;

import com.miniarm.dto.response.AuditLogDTO;
import com.miniarm.model.enums.AuditAction;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.UUID;

/** Read API over the audit trail. Tenant-scoped. */
public interface AuditService {

    Page<AuditLogDTO> search(AuditAction action, UUID userId, Pageable pageable);
}
