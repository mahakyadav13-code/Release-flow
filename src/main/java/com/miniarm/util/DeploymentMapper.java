package com.miniarm.util;

import com.miniarm.dto.response.DeploymentResponseDTO;
import com.miniarm.model.DeploymentRequest;

/** Stateless mapper from {@link DeploymentRequest} entity to {@link DeploymentResponseDTO}. */
public final class DeploymentMapper {

    private DeploymentMapper() {}

    public static DeploymentResponseDTO toDto(DeploymentRequest d) {
        if (d == null) return null;
        return new DeploymentResponseDTO(
                d.getId(),
                d.getServiceName(),
                d.getVersion(),
                d.getCommitSha(),
                d.getNotes(),
                d.getStatus(),
                d.getStartedAt(),
                d.getCompletedAt(),
                d.getDurationMs(),
                d.getEnvironment() != null ? d.getEnvironment().getId() : null,
                d.getEnvironment() != null ? d.getEnvironment().getName() : null,
                d.getOrganization() != null ? d.getOrganization().getId() : null,
                d.getTriggeredBy() != null ? d.getTriggeredBy().getId() : null,
                d.getRollbackOf() != null ? d.getRollbackOf().getId() : null,
                d.getCreatedAt(),
                d.getUpdatedAt()
        );
    }
}
