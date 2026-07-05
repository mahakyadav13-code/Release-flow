package com.miniarm.repository;

import com.miniarm.model.User;
import com.miniarm.model.enums.Role;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

/**
 * User lookup. All queries are scoped by organization to preserve tenant isolation —
 * a user from organization A must never load a user from organization B.
 */
@Repository
public interface UserRepository extends JpaRepository<User, UUID> {

    @Query("""
            select u from User u
            join fetch u.organization
            where u.email = :email
            """)
    Optional<User> findByEmailWithOrganization(@Param("email") String email);

    Optional<User> findByEmail(String email);

    boolean existsByEmail(String email);

    boolean existsByEmailAndOrganization_Id(String email, UUID organizationId);

    Optional<User> findByIdAndOrganization_Id(UUID id, UUID organizationId);

    Page<User> findAllByOrganization_Id(UUID organizationId, Pageable pageable);

    Page<User> findAllByOrganization_IdAndRole(UUID organizationId, Role role, Pageable pageable);

    long countByOrganization_Id(UUID organizationId);
}
