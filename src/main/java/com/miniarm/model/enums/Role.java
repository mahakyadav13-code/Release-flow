package com.miniarm.model.enums;

/**
 * Application roles for RBAC. Mapped to Spring Security authorities
 * as {@code ROLE_<name>} via {@link com.miniarm.security.UserPrincipal}.
 */
public enum Role {
    ADMIN,
    DEVELOPER,
    VIEWER
}
