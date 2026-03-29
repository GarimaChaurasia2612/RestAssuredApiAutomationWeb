package com.framework.client.rest;

import com.framework.auth.AuthStrategy;
import com.framework.client.ApiResponse;
import com.framework.client.ProtocolClient;
import com.framework.config.ConfigManager;
import com.framework.interceptor.Interceptor;
import com.framework.interceptor.LoggingInterceptor;
import io.qameta.allure.restassured.AllureRestAssured;
import io.restassured.RestAssured;
import io.restassured.builder.RequestSpecBuilder;
import io.restassured.filter.Filter;
import io.restassured.http.ContentType;
import io.restassured.response.Response;
import io.restassured.specification.RequestSpecification;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * REST protocol client built on top of Rest Assured.
 *
 * <p>Constructed via the inner {@link Builder} (Builder pattern). Supports:
 * <ul>
 *   <li>Pluggable auth strategies</li>
 *   <li>Pluggable interceptors (filters)</li>
 *   <li>Allure reporting integration</li>
 *   <li>Per-request query params and path params</li>
 * </ul>
 *
 * <p>Example:
 * <pre>
 *   RestClient client = RestClient.builder()
 *       .baseUrl("https://api.example.com")
 *       .auth(new BearerTokenAuth(token))
 *       .interceptor(new LoggingInterceptor())
 *       .build();
 *
 *   ApiResponse response = client.get("/users", Map.of("page", 1));
 * </pre>
 */
public class RestClient implements ProtocolClient {

    private static final Logger log = LoggerFactory.getLogger(RestClient.class);
    private static final String PROTOCOL = "REST";

    private final String baseUrl;
    private final AuthStrategy authStrategy;
    private final List<Filter> filters;
    private final ContentType defaultContentType;
    private final Map<String, String> defaultHeaders;

    private RestClient(Builder builder) {
        this.baseUrl = builder.baseUrl;
        this.authStrategy = builder.authStrategy;
        this.filters = Collections.unmodifiableList(new ArrayList<>(builder.filters));
        this.defaultContentType = builder.defaultContentType;
        this.defaultHeaders = Collections.unmodifiableMap(new HashMap<>(builder.defaultHeaders));
    }

    @Override
    public ApiResponse get(String path, Map<String, Object> params) {
        long start = System.currentTimeMillis();
        Response response = buildSpec()
                .queryParams(params == null ? Map.of() : params)
                .get(baseUrl + path);
        return toApiResponse(response, start);
    }

    @Override
    public ApiResponse post(String path, Object body) {
        long start = System.currentTimeMillis();
        Response response = buildSpec().body(body).post(baseUrl + path);
        return toApiResponse(response, start);
    }

    @Override
    public ApiResponse put(String path, Object body) {
        long start = System.currentTimeMillis();
        Response response = buildSpec().body(body).put(baseUrl + path);
        return toApiResponse(response, start);
    }

    @Override
    public ApiResponse delete(String path) {
        long start = System.currentTimeMillis();
        Response response = buildSpec().delete(baseUrl + path);
        return toApiResponse(response, start);
    }

    /**
     * Executes a PATCH request.
     */
    public ApiResponse patch(String path, Object body) {
        long start = System.currentTimeMillis();
        Response response = buildSpec().body(body).patch(baseUrl + path);
        return toApiResponse(response, start);
    }

    /**
     * Returns the underlying Rest Assured {@link RequestSpecification} for advanced usage.
     */
    public RequestSpecification buildSpec() {
        RequestSpecification spec = RestAssured.given()
                .contentType(defaultContentType);

        defaultHeaders.forEach(spec::header);
        filters.forEach(spec::filter);
        spec.filter(new AllureRestAssured());

        if (authStrategy != null) {
            authStrategy.apply(spec);
        }
        return spec;
    }

    @Override
    public String getProtocol() {
        return PROTOCOL;
    }

    private ApiResponse toApiResponse(Response response, long startMs) {
        long elapsed = System.currentTimeMillis() - startMs;
        Map<String, String> headers = new HashMap<>();
        response.headers().asList().forEach(h -> headers.put(h.getName(), h.getValue()));
        return ApiResponse.builder()
                .statusCode(response.statusCode())
                .body(response.body().asString())
                .headers(headers)
                .responseTimeMs(elapsed)
                .protocol(PROTOCOL)
                .build();
    }

    public static Builder builder() {
        return new Builder();
    }

    public static class Builder {
        private String baseUrl = ConfigManager.getInstance().getBaseUrl();
        private AuthStrategy authStrategy;
        private final List<Filter> filters = new ArrayList<>();
        private ContentType defaultContentType = ContentType.JSON;
        private final Map<String, String> defaultHeaders = new HashMap<>();

        public Builder baseUrl(String baseUrl) {
            this.baseUrl = baseUrl;
            return this;
        }

        public Builder auth(AuthStrategy authStrategy) {
            this.authStrategy = authStrategy;
            return this;
        }

        public Builder interceptor(Interceptor interceptor) {
            this.filters.add(interceptor);
            return this;
        }

        public Builder filter(Filter filter) {
            this.filters.add(filter);
            return this;
        }

        public Builder contentType(ContentType contentType) {
            this.defaultContentType = contentType;
            return this;
        }

        public Builder defaultHeader(String name, String value) {
            this.defaultHeaders.put(name, value);
            return this;
        }

        /** Adds the default logging interceptor. */
        public Builder withLogging() {
            ConfigManager cfg = ConfigManager.getInstance();
            return this.interceptor(new LoggingInterceptor(cfg.isPrettyPrint()));
        }

        public RestClient build() {
            return new RestClient(this);
        }
    }
}
