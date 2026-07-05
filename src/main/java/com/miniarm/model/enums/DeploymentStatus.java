package com.miniarm.model.enums;

/**
 * Lifecycle states for a deployment. Allowed transitions:
 * <pre>
 *   PENDING       -> IN_PROGRESS
 *   IN_PROGRESS   -> SUCCESS | FAILED
 *   SUCCESS|FAILED -> ROLLED_BACK
 * </pre>
 * Terminal states: {@link #ROLLED_BACK} and (after rollback) {@link #SUCCESS}/{@link #FAILED}.
 */
public enum DeploymentStatus {
    PENDING,
    IN_PROGRESS,
    SUCCESS,
    FAILED,
    ROLLED_BACK
}
