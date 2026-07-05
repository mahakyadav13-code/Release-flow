package com.miniarm.repository;

import com.miniarm.model.Environment;
import com.miniarm.model.enums.EnvironmentStatus;
import com.miniarm.model.enums.EnvironmentType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

/** Tenant-scoped lookup and filtering for {@link Environment}. */
@Repository
public interface EnvironmentRepository extends JpaRepository<Environment, UUID> {

    Optional<Environment> findByIdAndOrganization_Id(UUID id, UUID organizationId);

    boolean existsByNameAndOrganization_Id(String name, UUID organizationId);

    Page<Environment> findAllByOrganization_Id(UUID organizationId, Pageable pageable);

    Page<Environment> findAllByOrganization_IdAndType(UUID organizationId, EnvironmentType type, Pageable pageable);

    Page<Environment> findAllByOrganization_IdAndStatus(UUID organizationId, EnvironmentStatus status, Pageable pageable);

    Page<Environment> findAllByOrganization_IdAndTypeAndStatus(
            UUID organizationId, EnvironmentType type, EnvironmentStatus status, Pageable pageable);
}
