package com.miniarm.dto.response;

import com.miniarm.model.enums.DeploymentStatus;

import java.time.Instant;
import java.util.UUID;

/** Public projection of {@code DeploymentRequest}. */
public record DeploymentResponseDTO(
        UUID id,
        String serviceName,
        String version,
        String commitSha,
        String notes,
        DeploymentStatus status,
        Instant startedAt,
        Instant completedAt,
        Long durationMs,
        UUID environmentId,
        String environmentName,
        UUID organizationId,
        UUID triggeredByUserId,
        UUID rollbackOfId,
        Instant createdAt,
        Instant updatedAt
) {}
