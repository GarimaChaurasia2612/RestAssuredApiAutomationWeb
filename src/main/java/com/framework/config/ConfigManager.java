package com.framework.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.dataformat.yaml.YAMLFactory;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.InputStream;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Singleton configuration manager that loads environment-specific YAML config files.
 * Supports runtime environment switching via -Denv=&lt;environment&gt; system property.
 *
 * <p>Secret values (passwords, tokens, keys) are resolved with the following priority:
 * <ol>
 *   <li>Environment variable (e.g. {@code API_CLIENT_SECRET})</li>
 *   <li>Value from the YAML config file (used as a non-secret default/placeholder)</li>
 * </ol>
 *
 * <p>Usage:
 * <pre>
 *   ConfigManager config = ConfigManager.getInstance();
 *   String baseUrl = config.getBaseUrl();
 * </pre>
 */
public final class ConfigManager {

    private static final Logger log = LoggerFactory.getLogger(ConfigManager.class);
    private static final String DEFAULT_ENV = "local";
    private static final String ENV_PROPERTY = "env";
    private static final String CONFIG_PATH = "config/%s.yaml";

    private static volatile ConfigManager instance;
    private final EnvironmentConfig config;
    private static final ConcurrentHashMap<String, EnvironmentConfig> configCache = new ConcurrentHashMap<>();

    private ConfigManager(String env) {
        this.config = loadConfig(env);
    }

    /**
     * Returns the singleton ConfigManager for the active environment.
     */
    public static ConfigManager getInstance() {
        if (instance == null) {
            synchronized (ConfigManager.class) {
                if (instance == null) {
                    String env = System.getProperty(ENV_PROPERTY, DEFAULT_ENV);
                    log.info("Initializing ConfigManager for environment: {}", env);
                    instance = new ConfigManager(env);
                }
            }
        }
        return instance;
    }

    /**
     * Resets the singleton instance. Useful for test isolation.
     */
    public static synchronized void reset() {
        instance = null;
    }

    private EnvironmentConfig loadConfig(String env) {
        return configCache.computeIfAbsent(env, e -> {
            String resourcePath = String.format(CONFIG_PATH, e);
            log.debug("Loading config from classpath: {}", resourcePath);
            try (InputStream is = getClass().getClassLoader().getResourceAsStream(resourcePath)) {
                if (is == null) {
                    throw new ConfigException("Config file not found on classpath: " + resourcePath);
                }
                ObjectMapper mapper = new ObjectMapper(new YAMLFactory());
                mapper.findAndRegisterModules();
                EnvironmentConfig cfg = mapper.readValue(is, EnvironmentConfig.class);
                resolveSecrets(cfg);
                return cfg;
            } catch (ConfigException ce) {
                throw ce;
            } catch (Exception ex) {
                throw new ConfigException("Failed to load config for environment: " + e, ex);
            }
        });
    }

    /**
     * Resolves secret values from environment variables, falling back to YAML values.
     * Environment variable names follow the pattern API_&lt;FIELD_NAME&gt; (uppercase, underscored).
     */
    private void resolveSecrets(EnvironmentConfig cfg) {
        if (cfg.getAuth() == null) return;
        EnvironmentConfig.AuthConfig auth = cfg.getAuth();

        auth.setClientSecret(resolveSecret("API_CLIENT_SECRET", auth.getClientSecret()));
        auth.setApiKey(resolveSecret("API_KEY", auth.getApiKey()));
        auth.setBasicAuthPassword(resolveSecret("API_BASIC_PASSWORD", auth.getBasicAuthPassword()));
        auth.setClientId(resolveSecret("API_CLIENT_ID", auth.getClientId()));
        auth.setBasicAuthUser(resolveSecret("API_BASIC_USER", auth.getBasicAuthUser()));
        auth.setOauth2TokenUrl(resolveSecret("API_OAUTH2_TOKEN_URL", auth.getOauth2TokenUrl()));
    }

    /**
     * Returns the environment-variable value if present and non-blank, otherwise returns fallback.
     */
    private String resolveSecret(String envVarName, String fallback) {
        String envValue = System.getenv(envVarName);
        if (envValue != null && !envValue.isBlank()) {
            log.debug("Secret '{}' resolved from environment variable", envVarName);
            return envValue;
        }
        return fallback;
    }

    public String getBaseUrl() {
        return config.getBaseUrl();
    }

    public String getGraphqlUrl() {
        return config.getGraphqlUrl();
    }

    public String getGrpcHost() {
        return config.getGrpcHost();
    }

    public int getGrpcPort() {
        return config.getGrpcPort();
    }

    public String getOAuth2TokenUrl() {
        return config.getAuth().getOauth2TokenUrl();
    }

    public String getClientId() {
        return config.getAuth().getClientId();
    }

    public String getClientSecret() {
        return config.getAuth().getClientSecret();
    }

    public String getApiKey() {
        return config.getAuth().getApiKey();
    }

    public String getBasicAuthUser() {
        return config.getAuth().getBasicAuthUser();
    }

    public String getBasicAuthPassword() {
        return config.getAuth().getBasicAuthPassword();
    }

    public int getConnectionTimeoutMs() {
        return config.getTimeout().getConnectionTimeoutMs();
    }

    public int getReadTimeoutMs() {
        return config.getTimeout().getReadTimeoutMs();
    }

    public int getRetryMaxAttempts() {
        return config.getRetry().getMaxAttempts();
    }

    public long getRetryWaitDurationMs() {
        return config.getRetry().getWaitDurationMs();
    }

    public String getLogLevel() {
        return config.getLogging().getLevel();
    }

    public boolean isPrettyPrint() {
        return config.getLogging().isPrettyPrint();
    }

    public String getEnvironment() {
        return config.getEnvironment();
    }

    public EnvironmentConfig getRawConfig() {
        return config;
    }
}

    private static final Logger log = LoggerFactory.getLogger(ConfigManager.class);
    private static final String DEFAULT_ENV = "local";
    private static final String ENV_PROPERTY = "env";
    private static final String CONFIG_PATH = "config/%s.yaml";

    private static volatile ConfigManager instance;
    private final EnvironmentConfig config;
    private static final ConcurrentHashMap<String, EnvironmentConfig> configCache = new ConcurrentHashMap<>();

    private ConfigManager(String env) {
        this.config = loadConfig(env);
    }

    /**
     * Returns the singleton ConfigManager for the active environment.
     */
    public static ConfigManager getInstance() {
        if (instance == null) {
            synchronized (ConfigManager.class) {
                if (instance == null) {
                    String env = System.getProperty(ENV_PROPERTY, DEFAULT_ENV);
                    log.info("Initializing ConfigManager for environment: {}", env);
                    instance = new ConfigManager(env);
                }
            }
        }
        return instance;
    }

    /**
     * Resets the singleton instance. Useful for test isolation.
     */
    public static synchronized void reset() {
        instance = null;
    }

    private EnvironmentConfig loadConfig(String env) {
        return configCache.computeIfAbsent(env, e -> {
            String resourcePath = String.format(CONFIG_PATH, e);
            log.debug("Loading config from classpath: {}", resourcePath);
            try (InputStream is = getClass().getClassLoader().getResourceAsStream(resourcePath)) {
                if (is == null) {
                    throw new ConfigException("Config file not found on classpath: " + resourcePath);
                }
                ObjectMapper mapper = new ObjectMapper(new YAMLFactory());
                mapper.findAndRegisterModules();
                return mapper.readValue(is, EnvironmentConfig.class);
            } catch (ConfigException ce) {
                throw ce;
            } catch (Exception ex) {
                throw new ConfigException("Failed to load config for environment: " + e, ex);
            }
        });
    }

    public String getBaseUrl() {
        return config.getBaseUrl();
    }

    public String getGraphqlUrl() {
        return config.getGraphqlUrl();
    }

    public String getGrpcHost() {
        return config.getGrpcHost();
    }

    public int getGrpcPort() {
        return config.getGrpcPort();
    }

    public String getOAuth2TokenUrl() {
        return config.getAuth().getOauth2TokenUrl();
    }

    public String getClientId() {
        return config.getAuth().getClientId();
    }

    public String getClientSecret() {
        return config.getAuth().getClientSecret();
    }

    public String getApiKey() {
        return config.getAuth().getApiKey();
    }

    public String getBasicAuthUser() {
        return config.getAuth().getBasicAuthUser();
    }

    public String getBasicAuthPassword() {
        return config.getAuth().getBasicAuthPassword();
    }

    public int getConnectionTimeoutMs() {
        return config.getTimeout().getConnectionTimeoutMs();
    }

    public int getReadTimeoutMs() {
        return config.getTimeout().getReadTimeoutMs();
    }

    public int getRetryMaxAttempts() {
        return config.getRetry().getMaxAttempts();
    }

    public long getRetryWaitDurationMs() {
        return config.getRetry().getWaitDurationMs();
    }

    public String getLogLevel() {
        return config.getLogging().getLevel();
    }

    public boolean isPrettyPrint() {
        return config.getLogging().isPrettyPrint();
    }

    public String getEnvironment() {
        return config.getEnvironment();
    }

    public EnvironmentConfig getRawConfig() {
        return config;
    }
}
