package com.miniarm.exception;

/** 409. Thrown when a unique constraint would be violated (email, slug, env name). */
public class DuplicateResourceException extends RuntimeException {
    public DuplicateResourceException(String message) {
        super(message);
    }
}
