package com.framework.interceptor;

import io.restassured.filter.Filter;
import io.restassured.filter.FilterContext;
import io.restassured.response.Response;
import io.restassured.specification.FilterableRequestSpecification;
import io.restassured.specification.FilterableResponseSpecification;

/**
 * Base interceptor interface for RestAssured request/response pipeline.
 *
 * <p>Implementations can:
 * <ul>
 *   <li>Inspect or modify requests before they are sent</li>
 *   <li>Inspect or modify responses after they are received</li>
 * </ul>
 *
 * <p>Interceptors implement RestAssured's {@link Filter} interface so they integrate
 * natively with the filter chain.
 */
public interface Interceptor extends Filter {

    /**
     * Intercept the request before it is sent and/or process the response after receipt.
     */
    @Override
    Response filter(FilterableRequestSpecification requestSpec,
                    FilterableResponseSpecification responseSpec,
                    FilterContext ctx);

    /** Human-readable name used in logs. */
    String getName();
}
