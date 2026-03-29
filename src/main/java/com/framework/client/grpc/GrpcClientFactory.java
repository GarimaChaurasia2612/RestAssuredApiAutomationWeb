package com.framework.client.grpc;

import com.framework.config.ConfigManager;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.HashMap;
import java.util.Map;

/**
 * Factory for creating gRPC client instances.
 *
 * <p>Centralises channel configuration and keeps test code decoupled from
 * gRPC channel management details.
 *
 * <p>Example:
 * <pre>
 *   UserGrpcClient client = GrpcClientFactory.create(UserGrpcClient.class);
 * </pre>
 */
public final class GrpcClientFactory {

    private static final Logger log = LoggerFactory.getLogger(GrpcClientFactory.class);
    private static final Map<Class<?>, GrpcClient> CLIENT_REGISTRY = new HashMap<>();

    private GrpcClientFactory() {}

    /**
     * Creates (or returns a cached) gRPC client of the specified type.
     * Clients are registered once per type.
     */
    @SuppressWarnings("unchecked")
    public static synchronized <T extends GrpcClient> T create(Class<T> clientClass) {
        GrpcClient existing = CLIENT_REGISTRY.get(clientClass);
        if (existing != null) {
            return clientClass.cast(existing);
        }
        log.info("Creating gRPC client: {}", clientClass.getSimpleName());
        try {
            T client = clientClass.getDeclaredConstructor().newInstance();
            CLIENT_REGISTRY.put(clientClass, client);
            return client;
        } catch (Exception e) {
            throw new GrpcClientException("Could not instantiate gRPC client: " + clientClass.getName(), e);
        }
    }

    /**
     * Shuts down and removes all registered gRPC clients.
     * Call this in your test suite teardown.
     */
    public static synchronized void shutdownAll() {
        CLIENT_REGISTRY.values().forEach(client -> {
            try {
                client.close();
            } catch (Exception e) {
                log.warn("Error closing gRPC client: {}", e.getMessage());
            }
        });
        CLIENT_REGISTRY.clear();
        log.info("All gRPC clients shut down");
    }
}
