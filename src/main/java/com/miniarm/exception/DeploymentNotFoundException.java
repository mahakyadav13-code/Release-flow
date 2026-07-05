package com.miniarm.exception;

import java.util.UUID;

/** 404 specific to deployment lookups. */
public class DeploymentNotFoundException extends ResourceNotFoundException {
    public DeploymentNotFoundException(UUID id) {
        super("Deployment not found: " + id);
    }
}
