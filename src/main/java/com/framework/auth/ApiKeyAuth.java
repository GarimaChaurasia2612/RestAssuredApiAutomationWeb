package com.framework.auth;

import io.restassured.specification.RequestSpecification;

/**
 * Applies an API key either as a header or as a query parameter.
 */
public class ApiKeyAuth implements AuthStrategy {

    public enum Location {
        HEADER, QUERY_PARAM
    }

    private final String keyName;
    private final String keyValue;
    private final Location location;

    public ApiKeyAuth(String keyName, String keyValue, Location location) {
        this.keyName = keyName;
        this.keyValue = keyValue;
        this.location = location;
    }

    /** Convenience constructor that uses the header location by default. */
    public ApiKeyAuth(String keyName, String keyValue) {
        this(keyName, keyValue, Location.HEADER);
    }

    @Override
    public RequestSpecification apply(RequestSpecification spec) {
        if (location == Location.HEADER) {
            return spec.header(keyName, keyValue);
        } else {
            return spec.queryParam(keyName, keyValue);
        }
    }

    @Override
    public String getName() {
        return "ApiKey[" + location + "]";
    }
}
