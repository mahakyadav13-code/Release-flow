package com.miniarm.dto.response;

import com.miniarm.model.enums.DeploymentStatus;

import java.util.List;
import java.util.Map;

/**
 * Aggregate view returned by {@code GET /api/deployments/stats}.
 *
 * @param total                 total deployments in the tenant
 * @param successRate           fraction in [0,1]
 * @param averageDurationMs     average duration of SUCCESS deployments (null if none)
 * @param countsByStatus        breakdown across {@link DeploymentStatus}
 * @param recentFailures        latest failed deployments (limited)
 */
public record DeploymentStatsResponseDTO(
        long total,
        double successRate,
        Double averageDurationMs,
        Map<DeploymentStatus, Long> countsByStatus,
        List<DeploymentResponseDTO> recentFailures
) {}
