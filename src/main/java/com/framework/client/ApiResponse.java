package com.framework.client;

import lombok.Builder;
import lombok.Getter;

import java.util.Map;

/**
 * Unified response wrapper that abstracts away protocol-specific response objects.
 *
 * <p>All protocol clients return an {@code ApiResponse} so test assertions can be
 * written once and applied across REST, GraphQL, and gRPC.
 */
@Getter
@Builder
public class ApiResponse {

    private final int statusCode;
    private final String body;
    private final Map<String, String> headers;
    private final long responseTimeMs;
    private final String protocol;

    /** Convenience method: returns {@code true} if status is in the 2xx range. */
    public boolean isSuccess() {
        return statusCode >= 200 && statusCode < 300;
    }

    @Override
    public String toString() {
        return String.format("[%s] HTTP %d (%dms) %s", protocol, statusCode, responseTimeMs,
                body != null && body.length() > 200 ? body.substring(0, 200) + "..." : body);
    }
}
