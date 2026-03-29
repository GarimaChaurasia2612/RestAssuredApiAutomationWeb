package com.framework.interceptor;

import io.restassured.filter.FilterContext;
import io.restassured.filter.log.LogDetail;
import io.restassured.response.Response;
import io.restassured.specification.FilterableRequestSpecification;
import io.restassured.specification.FilterableResponseSpecification;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.UUID;

/**
 * Interceptor that logs request and response details with a correlation ID.
 *
 * <p>Each request gets a unique {@code X-Correlation-Id} header injected so
 * log lines can be correlated across systems.
 */
public class LoggingInterceptor implements Interceptor {

    private static final Logger log = LoggerFactory.getLogger(LoggingInterceptor.class);
    private final boolean prettyPrint;

    public LoggingInterceptor(boolean prettyPrint) {
        this.prettyPrint = prettyPrint;
    }

    public LoggingInterceptor() {
        this(true);
    }

    @Override
    public Response filter(FilterableRequestSpecification requestSpec,
                           FilterableResponseSpecification responseSpec,
                           FilterContext ctx) {
        String correlationId = UUID.randomUUID().toString();
        requestSpec.header("X-Correlation-Id", correlationId);

        logRequest(requestSpec, correlationId);
        long start = System.currentTimeMillis();
        Response response = ctx.next(requestSpec, responseSpec);
        long elapsed = System.currentTimeMillis() - start;
        logResponse(response, correlationId, elapsed);

        return response;
    }

    private void logRequest(FilterableRequestSpecification req, String correlationId) {
        log.info(">> [{}] {} {}", correlationId, req.getMethod(), req.getURI());
        if (log.isDebugEnabled()) {
            log.debug("   Headers : {}", req.getHeaders());
            if (req.getBody() != null) {
                log.debug("   Body    : {}", prettyPrint ? req.getBody() : "[body present]");
            }
        }
    }

    private void logResponse(Response response, String correlationId, long elapsedMs) {
        log.info("<< [{}] HTTP {} ({}ms)", correlationId, response.statusCode(), elapsedMs);
        if (log.isDebugEnabled()) {
            log.debug("   Headers : {}", response.headers());
            String body = response.body().asString();
            if (!body.isBlank()) {
                log.debug("   Body    : {}", prettyPrint ? body : "[body present]");
            }
        }
    }

    @Override
    public String getName() {
        return "LoggingInterceptor";
    }
}
