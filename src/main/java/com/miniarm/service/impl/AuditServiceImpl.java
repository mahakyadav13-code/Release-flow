package com.miniarm.service.impl;

import com.miniarm.dto.response.AuditLogDTO;
import com.miniarm.model.enums.AuditAction;
import com.miniarm.repository.AuditRepository;
import com.miniarm.security.CurrentUserProvider;
import com.miniarm.service.AuditService;
import com.miniarm.util.AuditMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

/**
 * Default {@link AuditService}. Read-only. Always scopes results to the authenticated
 * caller's organization so audit trails are never visible across tenants.
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AuditServiceImpl implements AuditService {

    private final AuditRepository auditRepository;
    private final CurrentUserProvider currentUserProvider;

    @Override
    public Page<AuditLogDTO> search(AuditAction action, UUID userId, Pageable pageable) {
        UUID orgId = currentUserProvider.requireCurrentOrganizationId();
        return auditRepository.search(orgId, action, userId, pageable)
                .map(AuditMapper::toDto);
    }
}
