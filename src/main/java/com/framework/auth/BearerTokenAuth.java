package com.framework.auth;

import io.restassured.specification.RequestSpecification;

/**
 * Applies a Bearer token to the Authorization header.
 */
public class BearerTokenAuth implements AuthStrategy {

    private final String token;

    public BearerTokenAuth(String token) {
        if (token == null || token.isBlank()) {
            throw new IllegalArgumentException("Bearer token must not be null or blank");
        }
        this.token = token;
    }

    @Override
    public RequestSpecification apply(RequestSpecification spec) {
        return spec.header("Authorization", "Bearer " + token);
    }

    @Override
    public String getName() {
        return "BearerToken";
    }
}
