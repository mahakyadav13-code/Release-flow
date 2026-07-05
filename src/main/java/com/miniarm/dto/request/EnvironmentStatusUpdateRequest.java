package com.miniarm.dto.request;

import com.miniarm.model.enums.EnvironmentStatus;
import jakarta.validation.constraints.NotNull;

/** Body of {@code PUT /api/environments/{id}/status}. */
public record EnvironmentStatusUpdateRequest(@NotNull EnvironmentStatus status) {}
