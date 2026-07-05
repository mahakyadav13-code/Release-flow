package com.miniarm.dto.request;

import com.miniarm.model.enums.EnvironmentStatus;
import com.miniarm.model.enums.EnvironmentType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.hibernate.validator.constraints.URL;

/** Body of {@code POST /api/environments}. {@code status} is optional; defaults to HEALTHY. */
public record EnvironmentRequest(
        @NotBlank @Size(max = 80) String name,
        @NotNull EnvironmentType type,
        EnvironmentStatus status,
        @URL @Size(max = 255) String endpointUrl
) {}
