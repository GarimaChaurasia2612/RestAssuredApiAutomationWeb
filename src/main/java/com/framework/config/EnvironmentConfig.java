package com.framework.config;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Represents environment-specific configuration loaded from YAML files.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class EnvironmentConfig {

    private String environment;
    private String baseUrl;
    private String graphqlUrl;
    private String grpcHost;
    private int grpcPort;
    private AuthConfig auth;
    private TimeoutConfig timeout;
    private RetryConfig retry;
    private LoggingConfig logging;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class AuthConfig {
        private String oauth2TokenUrl;
        private String clientId;
        private String clientSecret;
        private String apiKey;
        private String basicAuthUser;
        private String basicAuthPassword;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class TimeoutConfig {
        private int connectionTimeoutMs;
        private int readTimeoutMs;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class RetryConfig {
        private int maxAttempts;
        private long waitDurationMs;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class LoggingConfig {
        private String level;
        private boolean prettyPrint;
    }
}
