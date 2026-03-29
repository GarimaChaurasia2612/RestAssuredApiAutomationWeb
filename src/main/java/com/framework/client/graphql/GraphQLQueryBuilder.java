package com.framework.client.graphql;

import java.util.HashMap;
import java.util.Map;

/**
 * Fluent builder for constructing GraphQL queries and mutations programmatically.
 *
 * <p>Avoids raw string concatenation and makes queries easy to compose.
 *
 * <p>Example — query:
 * <pre>
 *   GraphQLRequest request = GraphQLQueryBuilder.query("GetUser")
 *       .field("id")
 *       .field("name")
 *       .field("email")
 *       .variable("id", "ID!", "1")
 *       .onType("user")
 *       .build();
 * </pre>
 *
 * <p>Example — mutation:
 * <pre>
 *   GraphQLRequest request = GraphQLQueryBuilder.mutation("CreateUser")
 *       .variable("name", "String!", "Alice")
 *       .variable("email", "String!", "alice@example.com")
 *       .field("id")
 *       .field("name")
 *       .onType("createUser")
 *       .build();
 * </pre>
 */
public class GraphQLQueryBuilder {

    public enum OperationType {
        QUERY, MUTATION
    }

    private final OperationType operationType;
    private final String operationName;
    private final StringBuilder fields = new StringBuilder();
    private final Map<String, Object> variableValues = new HashMap<>();
    private final StringBuilder variableDeclarations = new StringBuilder();
    private String typeName;

    private GraphQLQueryBuilder(OperationType type, String operationName) {
        this.operationType = type;
        this.operationName = operationName;
    }

    public static GraphQLQueryBuilder query(String operationName) {
        return new GraphQLQueryBuilder(OperationType.QUERY, operationName);
    }

    public static GraphQLQueryBuilder mutation(String operationName) {
        return new GraphQLQueryBuilder(OperationType.MUTATION, operationName);
    }

    /** Specifies the root field / type to query on. */
    public GraphQLQueryBuilder onType(String typeName) {
        this.typeName = typeName;
        return this;
    }

    /** Adds a selection field. */
    public GraphQLQueryBuilder field(String fieldName) {
        if (fields.length() > 0) {
            fields.append(" ");
        }
        fields.append(fieldName);
        return this;
    }

    /**
     * Adds a typed variable declaration and its runtime value.
     *
     * @param name  variable name (without the {@code $})
     * @param type  GraphQL type (e.g., {@code "ID!"})
     * @param value runtime value
     */
    public GraphQLQueryBuilder variable(String name, String type, Object value) {
        if (variableDeclarations.length() > 0) {
            variableDeclarations.append(", ");
        }
        variableDeclarations.append("$").append(name).append(": ").append(type);
        variableValues.put(name, value);
        return this;
    }

    /**
     * Builds the {@link GraphQLRequest}.
     */
    public GraphQLRequest build() {
        StringBuilder query = new StringBuilder();
        query.append(operationType.name().toLowerCase());
        query.append(" ").append(operationName);

        if (variableDeclarations.length() > 0) {
            query.append("(").append(variableDeclarations).append(")");
        }

        query.append(" { ");
        if (typeName != null) {
            query.append(typeName);
            if (variableValues.size() > 0) {
                query.append("(");
                variableValues.keySet().forEach(k ->
                        query.append(k).append(": $").append(k).append(" "));
                query.append(")");
            }
        }
        query.append(" { ").append(fields).append(" } }");

        return GraphQLRequest.builder()
                .query(query.toString())
                .variables(variableValues)
                .operationName(operationName)
                .build();
    }
}
