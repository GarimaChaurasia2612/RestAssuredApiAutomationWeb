package com.framework.client.rest;

import io.restassured.http.ContentType;
import lombok.Builder;
import lombok.Getter;

import java.util.HashMap;
import java.util.Map;

/**
 * Builder for constructing individual REST requests.
 *
 * <p>Separates request construction from execution, enabling reuse of partial
 * request templates and clear separation of concerns.
 *
 * <p>Example:
 * <pre>
 *   RestRequest request = RestRequest.builder()
 *       .method(HttpMethod.GET)
 *       .path("/users")
 *       .queryParam("page", "1")
 *       .header("X-Custom-Header", "value")
 *       .build();
 * </pre>
 */
@Getter
@Builder
public class RestRequest {

    public enum HttpMethod {
        GET, POST, PUT, PATCH, DELETE
    }

    private final HttpMethod method;
    private final String path;
    private final Object body;

    @Builder.Default
    private final Map<String, String> queryParams = new HashMap<>();

    @Builder.Default
    private final Map<String, String> pathParams = new HashMap<>();

    @Builder.Default
    private final Map<String, String> headers = new HashMap<>();

    @Builder.Default
    private final ContentType contentType = ContentType.JSON;
}
