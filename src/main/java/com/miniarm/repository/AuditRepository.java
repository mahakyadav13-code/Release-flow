package com.miniarm.repository;

import com.miniarm.model.AuditLog;
import com.miniarm.model.enums.AuditAction;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.UUID;

/**
 * Read-only query surface for {@link AuditLog}. Writes go through
 * {@code com.miniarm.util.AuditLogger} (ReleaseFlow audit utility) which uses
 * {@link #save(Object)} only.
 */
@Repository
public interface AuditRepository extends JpaRepository<AuditLog, UUID> {

    /**
     * Tenant-scoped search with optional filters. {@code null} values disable that filter.
     */
    @Query("""
            select a from AuditLog a
            where a.organization.id = :orgId
              and (:action is null or a.action = :action)
              and (:userId is null or a.user.id = :userId)
            order by a.createdAt desc
            """)
    Page<AuditLog> search(
            @Param("orgId") UUID organizationId,
            @Param("action") AuditAction action,
            @Param("userId") UUID userId,
            Pageable pageable);
}
