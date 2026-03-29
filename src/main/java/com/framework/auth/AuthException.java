package com.framework.auth;

/**
 * Thrown when authentication fails (e.g., token fetch, invalid credentials).
 */
public class AuthException extends RuntimeException {

    public AuthException(String message) {
        super(message);
    }

    public AuthException(String message, Throwable cause) {
        super(message, cause);
    }
}
