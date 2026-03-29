package com.framework.client;

import io.restassured.response.Response;

import java.util.Map;

/**
 * Unified interface for all protocol clients (REST, GraphQL, gRPC).
 * Tests program against this interface so protocol details are abstracted away.
 */
public interface ProtocolClient {

    /**
     * Execute a GET / query operation.
     *
     * @param path     endpoint path or query name
     * @param params   query parameters or variables
     * @return a unified response wrapper
     */
    ApiResponse get(String path, Map<String, Object> params);

    /**
     * Execute a POST / mutation operation.
     *
     * @param path    endpoint path or mutation name
     * @param body    request body / variables
     * @return a unified response wrapper
     */
    ApiResponse post(String path, Object body);

    /**
     * Execute a PUT / update operation.
     */
    ApiResponse put(String path, Object body);

    /**
     * Execute a DELETE / remove operation.
     */
    ApiResponse delete(String path);

    /** Returns the protocol name (e.g., "REST", "GraphQL", "gRPC"). */
    String getProtocol();
}
