package com.framework.retry;

import io.restassured.response.Response;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.concurrent.Callable;

/**
 * Executes a REST-Assured call with configurable retry semantics.
 *
 * <p>Retries are triggered when:
 * <ul>
 *   <li>The HTTP status code is in {@link RetryConfig#getRetryOnStatusCodes()}</li>
 *   <li>An exception is thrown and {@link RetryConfig#isRetryOnException()} is {@code true}</li>
 * </ul>
 *
 * <p>Example:
 * <pre>
 *   Response response = RetryExecutor.execute(
 *       () -> given().get("/users/1"),
 *       RetryConfig.defaultConfig()
 *   );
 * </pre>
 */
public final class RetryExecutor {

    private static final Logger log = LoggerFactory.getLogger(RetryExecutor.class);

    private RetryExecutor() {}

    /**
     * Executes {@code call} with default retry configuration.
     */
    public static Response execute(Callable<Response> call) {
        return execute(call, RetryConfig.defaultConfig());
    }

    /**
     * Executes {@code call} with the given retry configuration.
     */
    public static Response execute(Callable<Response> call, RetryConfig config) {
        int attempt = 0;
        Exception lastException = null;

        while (attempt < config.getMaxAttempts()) {
            attempt++;
            try {
                Response response = call.call();
                int status = response.statusCode();

                if (!config.getRetryOnStatusCodes().contains(status)) {
                    return response;
                }

                log.warn("Attempt {}/{}: received retryable status {}. Waiting {}ms...",
                        attempt, config.getMaxAttempts(), status, config.getWaitDuration().toMillis());

                if (attempt < config.getMaxAttempts()) {
                    sleep(config);
                } else {
                    return response; // return final response regardless
                }

            } catch (Exception e) {
                lastException = e;
                log.warn("Attempt {}/{}: exception occurred: {}", attempt, config.getMaxAttempts(), e.getMessage());
                if (!config.isRetryOnException() || attempt >= config.getMaxAttempts()) {
                    throw new RetryExhaustedException("All " + config.getMaxAttempts() + " attempts failed", e);
                }
                sleep(config);
            }
        }

        throw new RetryExhaustedException("All " + config.getMaxAttempts() + " attempts failed", lastException);
    }

    private static void sleep(RetryConfig config) {
        try {
            Thread.sleep(config.getWaitDuration().toMillis());
        } catch (InterruptedException ie) {
            Thread.currentThread().interrupt();
            throw new RetryExhaustedException("Retry interrupted", ie);
        }
    }
}
