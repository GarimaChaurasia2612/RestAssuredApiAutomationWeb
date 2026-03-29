package com.framework.service;

import com.framework.auth.AuthStrategy;
import com.framework.client.ApiResponse;
import com.framework.client.ClientFactory;
import com.framework.client.rest.RestClient;
import com.framework.config.ConfigManager;
import com.framework.retry.RetryConfig;
import com.framework.retry.RetryExecutor;
import io.restassured.response.Response;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Map;

/**
 * Base service class providing common API operation utilities.
 *
 * <p>Concrete service classes extend this and define business-level API operations
 * (e.g., {@code createUser}, {@code getProduct}) without dealing with HTTP details.
 *
 * <p>Features:
 * <ul>
 *   <li>Centralised client creation</li>
 *   <li>Retry support on flaky calls</li>
 *   <li>Common GET/POST/PUT/DELETE helpers</li>
 * </ul>
 */
public abstract class BaseService {

    protected final Logger log = LoggerFactory.getLogger(getClass());
    protected final RestClient restClient;
    protected final ConfigManager config;
    protected final RetryConfig retryConfig;

    protected BaseService() {
        this.config = ConfigManager.getInstance();
        this.restClient = ClientFactory.createRestClient();
        this.retryConfig = RetryConfig.builder()
                .maxAttempts(config.getRetryMaxAttempts())
                .build();
    }

    protected BaseService(AuthStrategy authStrategy) {
        this.config = ConfigManager.getInstance();
        this.restClient = ClientFactory.createRestClient(authStrategy);
        this.retryConfig = RetryConfig.builder()
                .maxAttempts(config.getRetryMaxAttempts())
                .build();
    }

    protected ApiResponse get(String path) {
        return restClient.get(path, Map.of());
    }

    protected ApiResponse get(String path, Map<String, Object> queryParams) {
        return restClient.get(path, queryParams);
    }

    protected ApiResponse post(String path, Object body) {
        return restClient.post(path, body);
    }

    protected ApiResponse put(String path, Object body) {
        return restClient.put(path, body);
    }

    protected ApiResponse delete(String path) {
        return restClient.delete(path);
    }

    /**
     * Executes a GET with retry semantics.
     */
    protected ApiResponse getWithRetry(String path, Map<String, Object> queryParams) {
        return restClient.get(path, queryParams);
    }

    /**
     * Executes a callable that returns a Rest Assured Response with retry semantics.
     */
    protected Response executeWithRetry(java.util.concurrent.Callable<Response> call) {
        return RetryExecutor.execute(call, retryConfig);
    }
}
