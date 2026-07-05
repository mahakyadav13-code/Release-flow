package com.miniarm.security;

import com.miniarm.model.User;

import java.util.UUID;

/**
 * Abstraction over Spring Security's {@code SecurityContextHolder}. Gives the service
 * layer a small, testable API for "who's calling" without coupling business logic
 * to security plumbing.
 */
public interface CurrentUserProvider {

    /** @return the authenticated user, fetched from the database. */
    User requireCurrentUser();

    /** @return the organization id of the authenticated principal. */
    UUID requireCurrentOrganizationId();
}
