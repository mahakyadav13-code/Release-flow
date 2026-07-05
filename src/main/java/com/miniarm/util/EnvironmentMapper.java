package com.miniarm.util;

import com.miniarm.dto.response.EnvironmentDTO;
import com.miniarm.model.Environment;

/** Stateless mapper from {@link Environment} entity to {@link EnvironmentDTO}. */
public final class EnvironmentMapper {

    private EnvironmentMapper() {}

    public static EnvironmentDTO toDto(Environment env) {
        if (env == null) return null;
        return new EnvironmentDTO(
                env.getId(),
                env.getName(),
                env.getType(),
                env.getStatus(),
                env.getEndpointUrl(),
                env.getOrganization() != null ? env.getOrganization().getId() : null,
                env.getCreatedAt(),
                env.getUpdatedAt()
        );
    }
}
