package com.miniarm.exception;

/** Generic 404. Thrown when a tenant-scoped lookup yields no row. */
public class ResourceNotFoundException extends RuntimeException {
    public ResourceNotFoundException(String message) {
        super(message);
    }
}
