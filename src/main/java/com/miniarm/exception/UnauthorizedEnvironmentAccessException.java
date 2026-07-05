package com.miniarm.exception;

/**
 * 403. Thrown when a caller attempts to operate on an environment
 * outside their organization (cross-tenant access attempt).
 */
public class UnauthorizedEnvironmentAccessException extends RuntimeException {
    public UnauthorizedEnvironmentAccessException(String message) {
        super(message);
    }
}
