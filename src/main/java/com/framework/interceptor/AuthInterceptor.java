package com.framework.interceptor;

import com.framework.auth.AuthStrategy;
import io.restassured.filter.FilterContext;
import io.restassured.response.Response;
import io.restassured.specification.FilterableRequestSpecification;
import io.restassured.specification.FilterableResponseSpecification;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Interceptor that injects authentication into every outgoing request using
 * a pluggable {@link AuthStrategy}.
 *
 * <p>Example usage:
 * <pre>
 *   AuthInterceptor authInterceptor = new AuthInterceptor(new BearerTokenAuth(token));
 *   RestClient client = RestClient.builder().interceptor(authInterceptor).build();
 * </pre>
 */
public class AuthInterceptor implements Interceptor {

    private static final Logger log = LoggerFactory.getLogger(AuthInterceptor.class);
    private final AuthStrategy authStrategy;

    public AuthInterceptor(AuthStrategy authStrategy) {
        this.authStrategy = authStrategy;
    }

    @Override
    public Response filter(FilterableRequestSpecification requestSpec,
                           FilterableResponseSpecification responseSpec,
                           FilterContext ctx) {
        log.debug("Applying auth strategy: {}", authStrategy.getName());
        authStrategy.apply(requestSpec);
        return ctx.next(requestSpec, responseSpec);
    }

    @Override
    public String getName() {
        return "AuthInterceptor[" + authStrategy.getName() + "]";
    }
}
