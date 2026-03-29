package com.framework.client.grpc;

/**
 * Thrown when a gRPC client operation fails.
 */
public class GrpcClientException extends RuntimeException {

    public GrpcClientException(String message) {
        super(message);
    }

    public GrpcClientException(String message, Throwable cause) {
        super(message, cause);
    }
}
