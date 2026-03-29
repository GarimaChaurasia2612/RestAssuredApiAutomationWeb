package com.framework.retry;

import lombok.Builder;
import lombok.Getter;

import java.time.Duration;
import java.util.Set;

/**
 * Configures retry behaviour for an API call.
 */
@Getter
@Builder
public class RetryConfig {

    /** Maximum number of attempts (including the first try). */
    @Builder.Default
    private final int maxAttempts = 3;

    /** Fixed wait duration between attempts. */
    @Builder.Default
    private final Duration waitDuration = Duration.ofSeconds(2);

    /** HTTP status codes that should trigger a retry. */
    @Builder.Default
    private final Set<Integer> retryOnStatusCodes = Set.of(429, 500, 502, 503, 504);

    /** Whether to retry on any exception. */
    @Builder.Default
    private final boolean retryOnException = true;

    public static RetryConfig defaultConfig() {
        return RetryConfig.builder().build();
    }
}
