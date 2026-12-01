package com.smas.backend.exception;

/**
 * Thrown when a requested entity (such as a server) does not exist.
 */
public class ResourceNotFoundException extends RuntimeException {

    public ResourceNotFoundException(String message) {
        super(message);
    }
}
