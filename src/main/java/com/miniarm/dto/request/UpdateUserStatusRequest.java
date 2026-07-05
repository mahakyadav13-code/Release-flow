package com.miniarm.dto.request;

import jakarta.validation.constraints.NotNull;

/** Body of {@code PUT /api/users/{id}/status}. {@code true} = active, {@code false} = deactivated. */
public record UpdateUserStatusRequest(@NotNull Boolean enabled) {}
