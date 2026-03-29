package com.framework.util;

/**
 * Thrown when an API response violates the OpenAPI contract specification.
 */
public class ContractViolationException extends RuntimeException {

    public ContractViolationException(String message) {
        super(message);
    }

    public ContractViolationException(String message, Throwable cause) {
        super(message, cause);
    }
}
