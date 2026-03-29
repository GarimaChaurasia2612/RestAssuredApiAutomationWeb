package com.framework.client.graphql;

import lombok.Builder;
import lombok.Getter;

import java.util.HashMap;
import java.util.Map;

/**
 * Represents a GraphQL request (query or mutation).
 *
 * <p>Example:
 * <pre>
 *   GraphQLRequest request = GraphQLRequest.builder()
 *       .query("query GetUser($id: ID!) { user(id: $id) { id name email } }")
 *       .variable("id", "1")
 *       .operationName("GetUser")
 *       .build();
 * </pre>
 */
@Getter
@Builder
public class GraphQLRequest {

    private final String query;

    @Builder.Default
    private final Map<String, Object> variables = new HashMap<>();

    private final String operationName;

    /** Returns true if this is a mutation (write) operation. */
    public boolean isMutation() {
        return query != null && query.trim().startsWith("mutation");
    }

    /** Returns true if this is a subscription. */
    public boolean isSubscription() {
        return query != null && query.trim().startsWith("subscription");
    }
}
