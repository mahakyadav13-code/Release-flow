package com.miniarm.dto.response;

import com.miniarm.model.enums.Role;

import java.time.Instant;
import java.util.UUID;

/** Public projection of {@code User}. The password hash is never exposed. */
public record UserDTO(
        UUID id,
        String fullName,
        String email,
        Role role,
        boolean enabled,
        UUID organizationId,
        Instant createdAt,
        Instant updatedAt
) {}
