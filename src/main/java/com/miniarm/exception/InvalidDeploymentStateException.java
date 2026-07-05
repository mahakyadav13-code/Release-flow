package com.miniarm.exception;

/** 409. Thrown when a status transition is not allowed by the deployment lifecycle. */
public class InvalidDeploymentStateException extends RuntimeException {
    public InvalidDeploymentStateException(String message) {
        super(message);
    }
}
