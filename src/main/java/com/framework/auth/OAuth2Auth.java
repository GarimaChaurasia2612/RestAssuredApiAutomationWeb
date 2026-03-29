package com.framework.auth;

import com.framework.config.ConfigManager;
import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import io.restassured.response.Response;
import io.restassured.specification.RequestSpecification;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Instant;
import java.util.concurrent.ConcurrentHashMap;

/**
 * OAuth2 client-credentials auth strategy with built-in token caching and auto-refresh.
 *
 * <p>Tokens are cached per client-id/scope key and refreshed automatically when they
 * expire (or are within the {@link #EXPIRY_BUFFER_SECONDS} expiry window).
 */
public class OAuth2Auth implements AuthStrategy {

    private static final Logger log = LoggerFactory.getLogger(OAuth2Auth.class);
    private static final int EXPIRY_BUFFER_SECONDS = 30;

    /** Shared token cache — thread-safe. */
    private static final ConcurrentHashMap<String, TokenEntry> TOKEN_CACHE = new ConcurrentHashMap<>();

    private final String tokenUrl;
    private final String clientId;
    private final String clientSecret;
    private final String scope;

    public OAuth2Auth(String tokenUrl, String clientId, String clientSecret, String scope) {
        this.tokenUrl = tokenUrl;
        this.clientId = clientId;
        this.clientSecret = clientSecret;
        this.scope = scope;
    }

    /** Convenience constructor that reads credentials from {@link ConfigManager}. */
    public OAuth2Auth() {
        ConfigManager cfg = ConfigManager.getInstance();
        this.tokenUrl = cfg.getOAuth2TokenUrl();
        this.clientId = cfg.getClientId();
        this.clientSecret = cfg.getClientSecret();
        this.scope = "openid";
    }

    @Override
    public RequestSpecification apply(RequestSpecification spec) {
        return spec.header("Authorization", "Bearer " + getAccessToken());
    }

    @Override
    public String getName() {
        return "OAuth2";
    }

    /**
     * Returns a valid access token, fetching or refreshing it as needed.
     */
    public String getAccessToken() {
        String cacheKey = clientId + ":" + scope;
        TokenEntry entry = TOKEN_CACHE.get(cacheKey);
        if (entry == null || entry.isExpired()) {
            synchronized (this) {
                entry = TOKEN_CACHE.get(cacheKey);
                if (entry == null || entry.isExpired()) {
                    log.info("Fetching new OAuth2 token for clientId={} scope={}", clientId, scope);
                    entry = fetchToken();
                    TOKEN_CACHE.put(cacheKey, entry);
                }
            }
        }
        return entry.accessToken;
    }

    /** Clears all cached tokens — useful for test isolation. */
    public static void clearCache() {
        TOKEN_CACHE.clear();
    }

    private TokenEntry fetchToken() {
        Response response = RestAssured.given()
                .contentType(ContentType.URLENC)
                .formParam("grant_type", "client_credentials")
                .formParam("client_id", clientId)
                .formParam("client_secret", clientSecret)
                .formParam("scope", scope)
                .post(tokenUrl);

        if (response.statusCode() != 200) {
            throw new AuthException("OAuth2 token fetch failed with status: " + response.statusCode()
                    + " body: " + response.body().asString());
        }

        String token = response.jsonPath().getString("access_token");
        int expiresIn = response.jsonPath().getInt("expires_in");
        Instant expiresAt = Instant.now().plusSeconds(expiresIn - EXPIRY_BUFFER_SECONDS);

        log.debug("OAuth2 token acquired; expires at {}", expiresAt);
        return new TokenEntry(token, expiresAt);
    }

    private static class TokenEntry {
        final String accessToken;
        final Instant expiresAt;

        TokenEntry(String accessToken, Instant expiresAt) {
            this.accessToken = accessToken;
            this.expiresAt = expiresAt;
        }

        boolean isExpired() {
            return Instant.now().isAfter(expiresAt);
        }
    }
}
