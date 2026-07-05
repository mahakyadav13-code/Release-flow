package com.miniarm.dto.request;

import com.miniarm.model.enums.DeploymentStatus;
import jakarta.validation.constraints.NotNull;

/** Body of {@code PUT /api/deployments/{id}/status}. */
public record DeploymentStatusUpdateRequest(@NotNull DeploymentStatus status) {}
