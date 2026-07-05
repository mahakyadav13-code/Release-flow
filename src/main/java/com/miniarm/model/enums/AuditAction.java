package com.miniarm.model.enums;

/**
 * Canonical set of auditable actions. New actions should be added here so the
 * enum acts as a contract between services and the audit query API.
 */
public enum AuditAction {
    USER_REGISTERED,
    USER_LOGGED_IN,
    USER_CREATED,
    USER_UPDATED,
    USER_DELETED,

    ORGANIZATION_CREATED,
    ORGANIZATION_UPDATED,

    ENVIRONMENT_CREATED,
    ENVIRONMENT_UPDATED,
    ENVIRONMENT_DELETED,
    STATUS_CHANGED,

    DEPLOY_TRIGGERED,
    DEPLOY_STATUS_CHANGED,
    DEPLOY_SUCCEEDED,
    DEPLOY_FAILED,
    ROLLBACK_TRIGGERED
}
