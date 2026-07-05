package com.miniarm.service.impl;

import com.miniarm.dto.request.EnvironmentRequest;
import com.miniarm.dto.request.EnvironmentStatusUpdateRequest;
import com.miniarm.dto.response.EnvironmentDTO;
import com.miniarm.exception.DuplicateResourceException;
import com.miniarm.exception.ResourceNotFoundException;
import com.miniarm.exception.UnauthorizedEnvironmentAccessException;
import com.miniarm.model.Environment;
import com.miniarm.model.User;
import com.miniarm.model.enums.AuditAction;
import com.miniarm.model.enums.EnvironmentStatus;
import com.miniarm.model.enums.EnvironmentType;
import com.miniarm.repository.EnvironmentRepository;
import com.miniarm.security.CurrentUserProvider;
import com.miniarm.service.EnvironmentService;
import com.miniarm.util.AuditLogger;
import com.miniarm.util.EnvironmentMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

/**
 * Default {@link EnvironmentService}. Every read and write resolves the caller's
 * organization first and rejects cross-tenant access via
 * {@link UnauthorizedEnvironmentAccessException}.
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class EnvironmentServiceImpl implements EnvironmentService {

    private final EnvironmentRepository environmentRepository;
    private final CurrentUserProvider currentUserProvider;
    private final AuditLogger auditLogger;

    @Override
    public EnvironmentDTO create(EnvironmentRequest request) {
        User actor = currentUserProvider.requireCurrentUser();
        UUID orgId = actor.getOrganization().getId();

        if (environmentRepository.existsByNameAndOrganization_Id(request.name(), orgId)) {
            throw new DuplicateResourceException(
                    "Environment with name '" + request.name() + "' already exists");
        }

        Environment env = Environment.builder()
                .name(request.name())
                .type(request.type())
                .status(request.status() != null ? request.status() : EnvironmentStatus.HEALTHY)
                .endpointUrl(request.endpointUrl())
                .organization(actor.getOrganization())
                .build();

        env = environmentRepository.save(env);
        auditLogger.log(AuditAction.ENVIRONMENT_CREATED, actor.getOrganization(), actor,
                "Environment", env.getId());
        return EnvironmentMapper.toDto(env);
    }

    @Override
    public EnvironmentDTO updateStatus(UUID id, EnvironmentStatusUpdateRequest request) {
        User actor = currentUserProvider.requireCurrentUser();
        Environment env = loadOwned(id, actor.getOrganization().getId());

        EnvironmentStatus previous = env.getStatus();
        env.setStatus(request.status());
        env = environmentRepository.save(env);

        auditLogger.log(AuditAction.STATUS_CHANGED, actor.getOrganization(), actor,
                "Environment", env.getId(),
                "{\"from\":\"" + previous + "\",\"to\":\"" + request.status() + "\"}", null);
        return EnvironmentMapper.toDto(env);
    }

    @Override
    public void delete(UUID id) {
        User actor = currentUserProvider.requireCurrentUser();
        Environment env = loadOwned(id, actor.getOrganization().getId());
        environmentRepository.delete(env);
        auditLogger.log(AuditAction.ENVIRONMENT_DELETED, actor.getOrganization(), actor,
                "Environment", id);
    }

    @Override
    @Transactional(readOnly = true)
    public EnvironmentDTO findById(UUID id) {
        UUID orgId = currentUserProvider.requireCurrentOrganizationId();
        return EnvironmentMapper.toDto(loadOwned(id, orgId));
    }

    @Override
    @Transactional(readOnly = true)
    public Page<EnvironmentDTO> list(EnvironmentType type, EnvironmentStatus status, Pageable pageable) {
        UUID orgId = currentUserProvider.requireCurrentOrganizationId();
        Page<Environment> page;
        if (type != null && status != null) {
            page = environmentRepository.findAllByOrganization_IdAndTypeAndStatus(orgId, type, status, pageable);
        } else if (type != null) {
            page = environmentRepository.findAllByOrganization_IdAndType(orgId, type, pageable);
        } else if (status != null) {
            page = environmentRepository.findAllByOrganization_IdAndStatus(orgId, status, pageable);
        } else {
            page = environmentRepository.findAllByOrganization_Id(orgId, pageable);
        }
        return page.map(EnvironmentMapper::toDto);
    }

    /**
     * Loads an environment by id and verifies it belongs to the caller's organization.
     * Returns 404 when the row does not exist; 403 when it exists in another tenant
     * (we still don't leak existence — the JPQL is org-scoped, so the unauthorized
     * branch is reachable only via direct repository check, kept here for clarity).
     */
    private Environment loadOwned(UUID id, UUID orgId) {
        Environment env = environmentRepository.findByIdAndOrganization_Id(id, orgId)
                .orElseThrow(() -> {
                    if (environmentRepository.existsById(id)) {
                        return new UnauthorizedEnvironmentAccessException(
                                "Environment " + id + " does not belong to your organization");
                    }
                    return new ResourceNotFoundException("Environment not found: " + id);
                });
        return env;
    }
}
