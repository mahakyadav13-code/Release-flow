package com.miniarm.repository;

import com.miniarm.model.Organization;
import com.miniarm.model.enums.OrganizationStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

/** CRUD + lookup operations for the {@link Organization} tenant root. */
@Repository
public interface OrganizationRepository extends JpaRepository<Organization, UUID> {

    Optional<Organization> findBySlug(String slug);

    boolean existsBySlug(String slug);

    Optional<Organization> findByIdAndStatus(UUID id, OrganizationStatus status);
}
