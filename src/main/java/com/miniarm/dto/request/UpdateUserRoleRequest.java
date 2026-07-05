package com.miniarm.dto.request;

import com.miniarm.model.enums.Role;
import jakarta.validation.constraints.NotNull;

/** Body of {@code PUT /api/users/{id}/role}. */
public record UpdateUserRoleRequest(@NotNull Role role) {}
