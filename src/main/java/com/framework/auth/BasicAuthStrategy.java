package com.framework.auth;

import io.restassured.specification.RequestSpecification;

/**
 * Applies HTTP Basic Authentication to the request.
 */
public class BasicAuthStrategy implements AuthStrategy {

    private final String username;
    private final String password;

    public BasicAuthStrategy(String username, String password) {
        this.username = username;
        this.password = password;
    }

    @Override
    public RequestSpecification apply(RequestSpecification spec) {
        return spec.auth().preemptive().basic(username, password);
    }

    @Override
    public String getName() {
        return "BasicAuth";
    }
}
