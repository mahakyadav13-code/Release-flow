package com.miniarm.dto.response;

import com.miniarm.model.enums.Role;

import java.util.UUID;

/**
 * Returned by {@code /api/auth/login}, {@code /api/auth/register}, and refresh endpoints.
 * Carries both tokens and the bare minimum profile fields the UI needs.
 */
public record AuthResponse(
        String accessToken,
        String refreshToken,
        String tokenType,
        long expiresInSeconds,
        UUID userId,
        String fullName,
        String email,
        Role role,
        UUID organizationId,
        String organizationSlug
) {}
