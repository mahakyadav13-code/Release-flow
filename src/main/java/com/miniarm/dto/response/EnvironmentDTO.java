package com.miniarm.dto.response;

import com.miniarm.model.enums.EnvironmentStatus;
import com.miniarm.model.enums.EnvironmentType;

import java.time.Instant;
import java.util.UUID;

/** Public projection of {@code Environment}. */
public record EnvironmentDTO(
        UUID id,
        String name,
        EnvironmentType type,
        EnvironmentStatus status,
        String endpointUrl,
        UUID organizationId,
        Instant createdAt,
        Instant updatedAt
) {}
