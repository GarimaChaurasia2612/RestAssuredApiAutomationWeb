package com.framework.client.graphql;

/**
 * Thrown when a GraphQL client operation fails.
 */
public class GraphQLClientException extends RuntimeException {

    public GraphQLClientException(String message) {
        super(message);
    }

    public GraphQLClientException(String message, Throwable cause) {
        super(message, cause);
    }
}
