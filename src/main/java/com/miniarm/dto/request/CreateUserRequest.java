package com.miniarm.dto.request;

import com.miniarm.model.enums.Role;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Body of {@code POST /api/users}. Adds a teammate to the caller's organization.
 * Only ADMIN may invoke this endpoint.
 */
public record CreateUserRequest(
        @NotBlank @Size(max = 80) String fullName,
        @NotBlank @Email @Size(max = 160) String email,
        @NotBlank @Size(min = 8, max = 72) String password,
        @NotNull Role role
) {}
