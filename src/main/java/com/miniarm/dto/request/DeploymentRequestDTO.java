package com.miniarm.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.UUID;

/**
 * Body of {@code POST /api/deployments}. Triggers a new deployment in {@code PENDING}.
 * The actual rollout is mocked by the service since this project simulates the workflow.
 */
public record DeploymentRequestDTO(

        @NotNull UUID environmentId,

        @NotBlank @Size(max = 120) String serviceName,

        @NotBlank @Size(max = 60)
        @Pattern(regexp = "^[A-Za-z0-9._+\\-]+$",
                message = "version must contain only letters, digits, '.', '_', '+', '-'")
        String version,

        @Size(max = 80) String commitSha,

        @Size(max = 500) String notes
) {}
