package com.framework.auth;

import io.restassured.specification.RequestSpecification;

/**
 * Strategy interface for all authentication mechanisms.
 * Implementations apply authentication to a RestAssured RequestSpecification.
 */
public interface AuthStrategy {

    /**
     * Applies authentication to the given request specification.
     *
     * @param spec the RequestSpecification to apply authentication to
     * @return the modified RequestSpecification
     */
    RequestSpecification apply(RequestSpecification spec);

    /**
     * Returns a display name for logging and reporting.
     */
    String getName();
}
