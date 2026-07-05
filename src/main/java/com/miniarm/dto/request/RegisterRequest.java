package com.miniarm.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Body of {@code POST /api/auth/register}. Creates the organization on first registration
 * and an ADMIN user inside it. Slug must be URL-safe.
 */
public record RegisterRequest(

        @NotBlank @Size(max = 80) String fullName,

        @NotBlank @Email @Size(max = 160) String email,

        @NotBlank @Size(min = 8, max = 72) String password,

        @NotBlank @Size(max = 120) String organizationName,

        @NotBlank @Size(max = 64)
        @Pattern(regexp = "^[a-z0-9]([a-z0-9-]{0,62}[a-z0-9])?$",
                message = "slug must be lowercase alphanumeric or dashes")
        String organizationSlug
) {}
