package com.lokesh.claims.exception;

/** Thrown when a unique value (such as an email) is already taken. Becomes HTTP 409. */
public class DuplicateResourceException extends RuntimeException {

    public DuplicateResourceException(String message) {
        super(message);
    }
}
