package com.miniarm.service.impl;

import com.miniarm.dto.request.DeploymentRequestDTO;
import com.miniarm.dto.request.DeploymentStatusUpdateRequest;
import com.miniarm.dto.response.DeploymentResponseDTO;
import com.miniarm.dto.response.DeploymentStatsResponseDTO;
import com.miniarm.exception.DeploymentNotFoundException;
import com.miniarm.exception.InvalidDeploymentStateException;
import com.miniarm.exception.ResourceNotFoundException;
import com.miniarm.exception.UnauthorizedEnvironmentAccessException;
import com.miniarm.model.DeploymentRequest;
import com.miniarm.model.Environment;
import com.miniarm.model.User;
import com.miniarm.model.enums.AuditAction;
import com.miniarm.model.enums.DeploymentStatus;
import com.miniarm.repository.DeploymentRepository;
import com.miniarm.repository.EnvironmentRepository;
import com.miniarm.security.CurrentUserProvider;
import com.miniarm.service.DeploymentService;
import com.miniarm.util.AuditLogger;
import com.miniarm.util.DeploymentMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Default {@link DeploymentService}.
 * <p>
 * Lifecycle invariants:
 * <pre>
 *   PENDING       -> IN_PROGRESS, FAILED
 *   IN_PROGRESS   -> SUCCESS, FAILED
 *   SUCCESS       -> ROLLED_BACK   (only via rollback flow)
 *   FAILED        -> ROLLED_BACK   (only via rollback flow)
 *   ROLLED_BACK   -> (terminal)
 * </pre>
 * The {@link #rollback(UUID)} flow creates a *new* deployment record that points back to
 * the original via {@code rollbackOf}, marks the original as {@code ROLLED_BACK}, and
 * audits both events.
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class DeploymentServiceImpl implements DeploymentService {

    private static final int RECENT_FAILURE_LIMIT = 5;

    private static final Map<DeploymentStatus, Set<DeploymentStatus>> ALLOWED_TRANSITIONS = Map.of(
            DeploymentStatus.PENDING,     Set.of(DeploymentStatus.IN_PROGRESS, DeploymentStatus.FAILED),
            DeploymentStatus.IN_PROGRESS, Set.of(DeploymentStatus.SUCCESS, DeploymentStatus.FAILED),
            DeploymentStatus.SUCCESS,     Set.of(),  // rollback only via dedicated endpoint
            DeploymentStatus.FAILED,      Set.of(),  // rollback only via dedicated endpoint
            DeploymentStatus.ROLLED_BACK, Set.of()
    );

    private final DeploymentRepository deploymentRepository;
    private final EnvironmentRepository environmentRepository;
    private final CurrentUserProvider currentUserProvider;
    private final AuditLogger auditLogger;

    @Override
    public DeploymentResponseDTO create(DeploymentRequestDTO request) {
        User actor = currentUserProvider.requireCurrentUser();
        UUID orgId = actor.getOrganization().getId();

        Environment env = environmentRepository.findByIdAndOrganization_Id(request.environmentId(), orgId)
                .orElseThrow(() -> {
                    if (environmentRepository.existsById(request.environmentId())) {
                        return new UnauthorizedEnvironmentAccessException(
                                "Environment " + request.environmentId() + " does not belong to your organization");
                    }
                    return new ResourceNotFoundException("Environment not found: " + request.environmentId());
                });

        DeploymentRequest deployment = DeploymentRequest.builder()
                .serviceName(request.serviceName())
                .version(request.version())
                .commitSha(request.commitSha())
                .notes(request.notes())
                .status(DeploymentStatus.PENDING)
                .startedAt(Instant.now())
                .organization(actor.getOrganization())
                .environment(env)
                .triggeredBy(actor)
                .build();

        deployment = deploymentRepository.save(deployment);
        auditLogger.log(AuditAction.DEPLOY_TRIGGERED, actor.getOrganization(), actor,
                "Deployment", deployment.getId(),
                "{\"service\":\"" + request.serviceName() + "\",\"version\":\"" + request.version() + "\"}", null);
        return DeploymentMapper.toDto(deployment);
    }

    @Override
    @Transactional(readOnly = true)
    public DeploymentResponseDTO findById(UUID id) {
        UUID orgId = currentUserProvider.requireCurrentOrganizationId();
        return DeploymentMapper.toDto(loadOwned(id, orgId));
    }

    @Override
    @Transactional(readOnly = true)
    public Page<DeploymentResponseDTO> list(UUID environmentId, DeploymentStatus status, Pageable pageable) {
        UUID orgId = currentUserProvider.requireCurrentOrganizationId();
        return deploymentRepository.search(orgId, environmentId, status, pageable)
                .map(DeploymentMapper::toDto);
    }

    @Override
    public DeploymentResponseDTO updateStatus(UUID id, DeploymentStatusUpdateRequest request) {
        User actor = currentUserProvider.requireCurrentUser();
        DeploymentRequest deployment = loadOwned(id, actor.getOrganization().getId());
        DeploymentStatus previous = deployment.getStatus();
        DeploymentStatus next = request.status();

        if (previous == next) {
            // idempotent no-op
            return DeploymentMapper.toDto(deployment);
        }
        if (!ALLOWED_TRANSITIONS.getOrDefault(previous, Set.of()).contains(next)) {
            throw new InvalidDeploymentStateException(
                    "Illegal transition " + previous + " -> " + next +
                            (previous == DeploymentStatus.SUCCESS || previous == DeploymentStatus.FAILED
                                    ? " (use rollback endpoint instead)" : ""));
        }

        deployment.setStatus(next);
        if (next == DeploymentStatus.SUCCESS || next == DeploymentStatus.FAILED) {
            deployment.markCompleted(Instant.now());
        }
        deployment = deploymentRepository.save(deployment);

        AuditAction action = switch (next) {
            case SUCCESS -> AuditAction.DEPLOY_SUCCEEDED;
            case FAILED -> AuditAction.DEPLOY_FAILED;
            default -> AuditAction.DEPLOY_STATUS_CHANGED;
        };
        auditLogger.log(action, actor.getOrganization(), actor,
                "Deployment", deployment.getId(),
                "{\"from\":\"" + previous + "\",\"to\":\"" + next + "\"}", null);
        return DeploymentMapper.toDto(deployment);
    }

    @Override
    public DeploymentResponseDTO rollback(UUID id) {
        User actor = currentUserProvider.requireCurrentUser();
        DeploymentRequest original = loadOwned(id, actor.getOrganization().getId());

        if (original.getStatus() != DeploymentStatus.SUCCESS && original.getStatus() != DeploymentStatus.FAILED) {
            throw new InvalidDeploymentStateException(
                    "Only SUCCESS or FAILED deployments can be rolled back. Current status: " + original.getStatus());
        }

        Instant now = Instant.now();

        // Create a sibling deployment representing the rollback action.
        DeploymentRequest rollback = DeploymentRequest.builder()
                .serviceName(original.getServiceName())
                .version(original.getVersion() + "-rollback")
                .commitSha(original.getCommitSha())
                .notes("Rollback of deployment " + original.getId())
                .status(DeploymentStatus.SUCCESS)
                .startedAt(now)
                .completedAt(now)
                .durationMs(0L)
                .organization(actor.getOrganization())
                .environment(original.getEnvironment())
                .triggeredBy(actor)
                .rollbackOf(original)
                .build();
        rollback = deploymentRepository.save(rollback);

        // Mark the original as rolled back.
        original.setStatus(DeploymentStatus.ROLLED_BACK);
        deploymentRepository.save(original);

        auditLogger.log(AuditAction.ROLLBACK_TRIGGERED, actor.getOrganization(), actor,
                "Deployment", original.getId(),
                "{\"rollbackId\":\"" + rollback.getId() + "\"}", null);
        return DeploymentMapper.toDto(rollback);
    }

    @Override
    @Transactional(readOnly = true)
    public DeploymentStatsResponseDTO getStats() {
        UUID orgId = currentUserProvider.requireCurrentOrganizationId();

        long total = deploymentRepository.countByOrganization_Id(orgId);
        Double successRate = deploymentRepository.findSuccessRate(orgId);
        Double avgDuration = deploymentRepository.findAverageDurationMs(orgId);

        Map<DeploymentStatus, Long> counts = new EnumMap<>(DeploymentStatus.class);
        for (DeploymentStatus s : DeploymentStatus.values()) {
            counts.put(s, 0L);
        }
        for (Object[] row : deploymentRepository.countByStatusGrouped(orgId)) {
            counts.put((DeploymentStatus) row[0], ((Number) row[1]).longValue());
        }

        Pageable recent = PageRequest.of(0, RECENT_FAILURE_LIMIT, Sort.by(Sort.Direction.DESC, "createdAt"));
        List<DeploymentResponseDTO> recentFailures = deploymentRepository.findRecentFailures(orgId, recent)
                .stream()
                .map(DeploymentMapper::toDto)
                .toList();

        return new DeploymentStatsResponseDTO(
                total,
                successRate != null ? successRate : 0.0,
                avgDuration,
                counts,
                recentFailures
        );
    }

    private DeploymentRequest loadOwned(UUID id, UUID orgId) {
        return deploymentRepository.findByIdAndOrganization_Id(id, orgId)
                .orElseThrow(() -> {
                    if (deploymentRepository.existsById(id)) {
                        return new UnauthorizedEnvironmentAccessException(
                                "Deployment " + id + " does not belong to your organization");
                    }
                    return new DeploymentNotFoundException(id);
                });
    }
}
