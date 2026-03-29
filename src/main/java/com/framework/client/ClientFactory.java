package com.framework.client;

import com.framework.auth.AuthStrategy;
import com.framework.client.graphql.GraphQLClient;
import com.framework.client.rest.RestClient;
import com.framework.interceptor.LoggingInterceptor;
import com.framework.config.ConfigManager;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Factory that creates protocol-specific clients ({@link RestClient}, {@link GraphQLClient}).
 *
 * <p>Implements the Factory pattern to centralise client construction and ensure
 * consistent defaults (logging, auth, timeouts) across all tests.
 *
 * <p>Example:
 * <pre>
 *   RestClient restClient = ClientFactory.createRestClient();
 *   GraphQLClient gqlClient = ClientFactory.createGraphQLClient(new BearerTokenAuth(token));
 * </pre>
 */
public final class ClientFactory {

    private static final Logger log = LoggerFactory.getLogger(ClientFactory.class);

    private ClientFactory() {}

    /** Creates a default {@link RestClient} with logging. */
    public static RestClient createRestClient() {
        log.debug("Creating default RestClient");
        return RestClient.builder().withLogging().build();
    }

    /** Creates a {@link RestClient} with a specific auth strategy. */
    public static RestClient createRestClient(AuthStrategy auth) {
        log.debug("Creating RestClient with auth: {}", auth.getName());
        return RestClient.builder().auth(auth).withLogging().build();
    }

    /** Creates a {@link RestClient} for a specific base URL. */
    public static RestClient createRestClient(String baseUrl, AuthStrategy auth) {
        log.debug("Creating RestClient baseUrl={} auth={}", baseUrl, auth.getName());
        return RestClient.builder().baseUrl(baseUrl).auth(auth).withLogging().build();
    }

    /** Creates a default {@link GraphQLClient} with logging. */
    public static GraphQLClient createGraphQLClient() {
        log.debug("Creating default GraphQLClient");
        return GraphQLClient.builder().withLogging().build();
    }

    /** Creates a {@link GraphQLClient} with a specific auth strategy. */
    public static GraphQLClient createGraphQLClient(AuthStrategy auth) {
        log.debug("Creating GraphQLClient with auth: {}", auth.getName());
        return GraphQLClient.builder().auth(auth).withLogging().build();
    }
}
