package com.lokesh.claims.exception;

/**
 * Thrown when a request is well-formed but breaks an insurance rule,
 * for example claiming more than the remaining cover. Becomes HTTP 422.
 */
public class BusinessRuleException extends RuntimeException {

    public BusinessRuleException(String message) {
        super(message);
    }
}
