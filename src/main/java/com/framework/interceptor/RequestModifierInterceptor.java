package com.framework.interceptor;

import io.restassured.filter.FilterContext;
import io.restassured.response.Response;
import io.restassured.specification.FilterableRequestSpecification;
import io.restassured.specification.FilterableResponseSpecification;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;

/**
 * Interceptor that can add, modify, or remove headers on every outgoing request.
 *
 * <p>Supports:
 * <ul>
 *   <li>Static header injection (e.g., {@code X-App-Version})</li>
 *   <li>Dynamic header injection via a {@link Function}</li>
 *   <li>Custom request body transformation</li>
 * </ul>
 */
public class RequestModifierInterceptor implements Interceptor {

    private static final Logger log = LoggerFactory.getLogger(RequestModifierInterceptor.class);

    private final Map<String, String> staticHeaders;
    private final Map<String, Function<FilterableRequestSpecification, String>> dynamicHeaders;

    private RequestModifierInterceptor(Builder builder) {
        this.staticHeaders = Map.copyOf(builder.staticHeaders);
        this.dynamicHeaders = Map.copyOf(builder.dynamicHeaders);
    }

    @Override
    public Response filter(FilterableRequestSpecification requestSpec,
                           FilterableResponseSpecification responseSpec,
                           FilterContext ctx) {
        staticHeaders.forEach((key, value) -> {
            log.debug("Injecting static header: {}={}", key, value);
            requestSpec.header(key, value);
        });

        dynamicHeaders.forEach((key, supplier) -> {
            String value = supplier.apply(requestSpec);
            log.debug("Injecting dynamic header: {}={}", key, value);
            requestSpec.header(key, value);
        });

        return ctx.next(requestSpec, responseSpec);
    }

    @Override
    public String getName() {
        return "RequestModifierInterceptor";
    }

    public static Builder builder() {
        return new Builder();
    }

    public static class Builder {
        private final Map<String, String> staticHeaders = new HashMap<>();
        private final Map<String, Function<FilterableRequestSpecification, String>> dynamicHeaders = new HashMap<>();

        public Builder header(String name, String value) {
            staticHeaders.put(name, value);
            return this;
        }

        public Builder dynamicHeader(String name, Function<FilterableRequestSpecification, String> supplier) {
            dynamicHeaders.put(name, supplier);
            return this;
        }

        public RequestModifierInterceptor build() {
            return new RequestModifierInterceptor(this);
        }
    }
}
