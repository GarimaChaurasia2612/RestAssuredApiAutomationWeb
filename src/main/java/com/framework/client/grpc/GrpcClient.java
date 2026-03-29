package com.framework.client.grpc;

import com.framework.config.ConfigManager;
import io.grpc.ManagedChannel;
import io.grpc.ManagedChannelBuilder;
import io.grpc.Metadata;
import io.grpc.stub.MetadataUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * Base gRPC client that manages channel lifecycle and common concerns such as
 * header injection (auth, correlation IDs) and graceful shutdown.
 *
 * <p>Extend this class for each gRPC service under test:
 * <pre>
 *   public class UserGrpcClient extends GrpcClient {
 *       private final UserServiceGrpc.UserServiceBlockingStub stub;
 *
 *       public UserGrpcClient() {
 *           super(ConfigManager.getInstance().getGrpcHost(),
 *                 ConfigManager.getInstance().getGrpcPort());
 *           this.stub = UserServiceGrpc.newBlockingStub(channel)
 *                         .withInterceptors(buildInterceptors());
 *       }
 *   }
 * </pre>
 */
public abstract class GrpcClient implements AutoCloseable {

    private static final Logger log = LoggerFactory.getLogger(GrpcClient.class);

    protected final ManagedChannel channel;
    private final Map<String, String> defaultHeaders;

    protected GrpcClient(String host, int port) {
        this(host, port, new HashMap<>(), false);
    }

    protected GrpcClient(String host, int port, Map<String, String> defaultHeaders, boolean useTls) {
        this.defaultHeaders = Map.copyOf(defaultHeaders);
        log.info("Creating gRPC channel to {}:{} (TLS={})", host, port, useTls);
        ManagedChannelBuilder<?> builder = ManagedChannelBuilder.forAddress(host, port);
        if (!useTls) {
            builder.usePlaintext();
        }
        this.channel = builder.build();
    }

    /**
     * Builds gRPC Metadata (headers) from {@link #defaultHeaders} and any additional headers.
     */
    protected Metadata buildMetadata(Map<String, String> extraHeaders) {
        Metadata metadata = new Metadata();
        defaultHeaders.forEach((key, value) ->
                metadata.put(Metadata.Key.of(key, Metadata.ASCII_STRING_MARSHALLER), value));
        if (extraHeaders != null) {
            extraHeaders.forEach((key, value) ->
                    metadata.put(Metadata.Key.of(key, Metadata.ASCII_STRING_MARSHALLER), value));
        }
        return metadata;
    }

    /**
     * Returns a client interceptor that injects a Bearer token into every call.
     */
    protected io.grpc.ClientInterceptor bearerTokenInterceptor(String token) {
        Metadata headers = new Metadata();
        headers.put(
                Metadata.Key.of("authorization", Metadata.ASCII_STRING_MARSHALLER),
                "Bearer " + token
        );
        return MetadataUtils.newAttachHeadersInterceptor(headers);
    }

    @Override
    public void close() {
        if (channel != null && !channel.isShutdown()) {
            try {
                channel.shutdown().awaitTermination(5, TimeUnit.SECONDS);
                log.info("gRPC channel shut down gracefully");
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                channel.shutdownNow();
                log.warn("gRPC channel shutdown interrupted");
            }
        }
    }

    public boolean isChannelReady() {
        return !channel.isShutdown() && !channel.isTerminated();
    }
}
