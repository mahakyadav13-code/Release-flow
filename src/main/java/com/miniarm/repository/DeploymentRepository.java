package com.miniarm.repository;

import com.miniarm.model.DeploymentRequest;
import com.miniarm.model.enums.DeploymentStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Deployment query surface. Filtering, pagination, and aggregate stats live here so the
 * service layer can stay thin. All aggregate queries are organization-scoped.
 */
@Repository
public interface DeploymentRepository extends JpaRepository<DeploymentRequest, UUID> {

    Optional<DeploymentRequest> findByIdAndOrganization_Id(UUID id, UUID organizationId);

    Page<DeploymentRequest> findAllByOrganization_Id(UUID organizationId, Pageable pageable);

    /**
     * Dynamic filtering with optional environment / status. Pass {@code null} to skip a filter.
     * Using {@code is null} guards is a common Spring Data pattern for optional criteria
     * without resorting to Specifications.
     */
    @Query("""
            select d from DeploymentRequest d
            where d.organization.id = :orgId
              and (:envId is null or d.environment.id = :envId)
              and (:status is null or d.status = :status)
            """)
    Page<DeploymentRequest> search(
            @Param("orgId") UUID organizationId,
            @Param("envId") UUID environmentId,
            @Param("status") DeploymentStatus status,
            Pageable pageable);

    long countByOrganization_IdAndStatus(UUID organizationId, DeploymentStatus status);

    long countByOrganization_Id(UUID organizationId);

    /**
     * Success rate as a fraction (0.0 - 1.0). Returns 0 when no deployments exist
     * to avoid division-by-zero at the call site.
     */
    @Query("""
            select case when count(d) = 0 then 0.0 else
                    (sum(case when d.status = com.miniarm.model.enums.DeploymentStatus.SUCCESS then 1 else 0 end) * 1.0)
                    / count(d)
                    end
            from DeploymentRequest d
            where d.organization.id = :orgId
            """)
    Double findSuccessRate(@Param("orgId") UUID organizationId);

    /** Average duration in milliseconds across SUCCESS deployments. {@code null} when none exist. */
    @Query("""
            select avg(d.durationMs) from DeploymentRequest d
            where d.organization.id = :orgId
              and d.status = com.miniarm.model.enums.DeploymentStatus.SUCCESS
              and d.durationMs is not null
            """)
    Double findAverageDurationMs(@Param("orgId") UUID organizationId);

    @Query("""
            select d from DeploymentRequest d
            where d.organization.id = :orgId
              and d.status = com.miniarm.model.enums.DeploymentStatus.FAILED
            order by d.createdAt desc
            """)
    List<DeploymentRequest> findRecentFailures(@Param("orgId") UUID organizationId, Pageable pageable);

    @Query("""
            select d.status, count(d) from DeploymentRequest d
            where d.organization.id = :orgId
            group by d.status
            """)
    List<Object[]> countByStatusGrouped(@Param("orgId") UUID organizationId);
}
