package com.framework.client.graphql;

import com.framework.auth.AuthStrategy;
import com.framework.client.ApiResponse;
import com.framework.client.ProtocolClient;
import com.framework.config.ConfigManager;
import com.framework.interceptor.Interceptor;
import com.framework.interceptor.LoggingInterceptor;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.qameta.allure.restassured.AllureRestAssured;
import io.restassured.RestAssured;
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
 * GraphQL protocol client.
 *
 * <p>All GraphQL operations (queries and mutations) are sent as HTTP POST requests
 * to the configured GraphQL endpoint. The client serialises {@link GraphQLRequest}
 * objects to JSON and deserialises the response body.
 *
 * <p>Example:
 * <pre>
 *   GraphQLClient client = GraphQLClient.builder()
 *       .auth(new BearerTokenAuth(token))
 *       .build();
 *
 *   GraphQLRequest request = GraphQLQueryBuilder.query("GetUser")
 *       .onType("user")
 *       .field("id").field("name")
 *       .variable("id", "ID!", userId)
 *       .build();
 *
 *   ApiResponse response = client.execute(request);
 * </pre>
 */
public class GraphQLClient implements ProtocolClient {

    private static final Logger log = LoggerFactory.getLogger(GraphQLClient.class);
    private static final String PROTOCOL = "GraphQL";
    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    private final String graphqlUrl;
    private final AuthStrategy authStrategy;
    private final List<Filter> filters;

    private GraphQLClient(Builder builder) {
        this.graphqlUrl = builder.graphqlUrl;
        this.authStrategy = builder.authStrategy;
        this.filters = Collections.unmodifiableList(new ArrayList<>(builder.filters));
    }

    /**
     * Executes a GraphQL request (query or mutation).
     */
    public ApiResponse execute(GraphQLRequest request) {
        try {
            Map<String, Object> body = new HashMap<>();
            body.put("query", request.getQuery());
            if (request.getOperationName() != null) {
                body.put("operationName", request.getOperationName());
            }
            if (request.getVariables() != null && !request.getVariables().isEmpty()) {
                body.put("variables", request.getVariables());
            }

            String jsonBody = OBJECT_MAPPER.writeValueAsString(body);
            long start = System.currentTimeMillis();
            Response response = buildSpec()
                    .body(jsonBody)
                    .post(graphqlUrl);
            long elapsed = System.currentTimeMillis() - start;

            log.debug("GraphQL {} executed in {}ms", request.getOperationName(), elapsed);

            Map<String, String> headers = new HashMap<>();
            response.headers().asList().forEach(h -> headers.put(h.getName(), h.getValue()));

            return ApiResponse.builder()
                    .statusCode(response.statusCode())
                    .body(response.body().asString())
                    .headers(headers)
                    .responseTimeMs(elapsed)
                    .protocol(PROTOCOL)
                    .build();

        } catch (Exception e) {
            throw new GraphQLClientException("Failed to execute GraphQL request: " + e.getMessage(), e);
        }
    }

    // ProtocolClient interface methods delegate to execute()
    @Override
    public ApiResponse get(String path, Map<String, Object> params) {
        GraphQLRequest request = GraphQLRequest.builder()
                .query("query { " + path + " }")
                .variables(params != null ? params : Map.of())
                .build();
        return execute(request);
    }

    @Override
    public ApiResponse post(String path, Object body) {
        String bodyStr = body instanceof String ? (String) body : body.toString();
        GraphQLRequest request = GraphQLRequest.builder()
                .query(bodyStr)
                .build();
        return execute(request);
    }

    @Override
    public ApiResponse put(String path, Object body) {
        return post(path, body);
    }

    @Override
    public ApiResponse delete(String path) {
        GraphQLRequest request = GraphQLRequest.builder()
                .query("mutation { delete_" + path + " }")
                .build();
        return execute(request);
    }

    @Override
    public String getProtocol() {
        return PROTOCOL;
    }

    private RequestSpecification buildSpec() {
        RequestSpecification spec = RestAssured.given()
                .contentType(ContentType.JSON);
        filters.forEach(spec::filter);
        spec.filter(new AllureRestAssured());
        if (authStrategy != null) {
            authStrategy.apply(spec);
        }
        return spec;
    }

    public static Builder builder() {
        return new Builder();
    }

    public static class Builder {
        private String graphqlUrl = ConfigManager.getInstance().getGraphqlUrl();
        private AuthStrategy authStrategy;
        private final List<Filter> filters = new ArrayList<>();

        public Builder graphqlUrl(String graphqlUrl) {
            this.graphqlUrl = graphqlUrl;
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

        public Builder withLogging() {
            ConfigManager cfg = ConfigManager.getInstance();
            return this.interceptor(new LoggingInterceptor(cfg.isPrettyPrint()));
        }

        public GraphQLClient build() {
            return new GraphQLClient(this);
        }
    }
}
