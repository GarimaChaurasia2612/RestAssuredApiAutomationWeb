package com.framework.graphql;

import com.framework.base.BaseTest;
import com.framework.client.ApiResponse;
import com.framework.client.graphql.GraphQLClient;
import com.framework.client.graphql.GraphQLQueryBuilder;
import com.framework.client.graphql.GraphQLRequest;
import com.framework.util.AssertionUtil;
import com.framework.util.JsonUtil;
import io.qameta.allure.*;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;

/**
 * GraphQL API tests.
 *
 * <p>Demonstrates:
 * <ul>
 *   <li>Query and mutation execution</li>
 *   <li>Using the {@link GraphQLQueryBuilder} to build queries</li>
 *   <li>Direct {@link GraphQLRequest} construction for raw queries</li>
 *   <li>Error handling for GraphQL errors</li>
 * </ul>
 */
@Epic("User Management")
@Feature("GraphQL API")
public class GraphQLApiTest extends BaseTest {

    private GraphQLClient gqlClient;

    @BeforeClass
    public void setUpClass() {
        gqlClient = graphQLClient;
    }

    @Test(groups = {"smoke", "regression"})
    @Story("Get User via GraphQL")
    @Severity(SeverityLevel.CRITICAL)
    @Description("Verify that a user can be fetched via a GraphQL query")
    public void testGetUser_graphqlQuery_returns200() {
        GraphQLRequest request = GraphQLQueryBuilder.query("GetUser")
                .onType("user")
                .field("id")
                .field("name")
                .field("email")
                .field("role")
                .variable("id", "ID!", "1")
                .build();

        attachToAllure("GraphQL Query", request.getQuery());
        attachToAllure("GraphQL Variables", JsonUtil.toJson(request.getVariables()));

        ApiResponse response = gqlClient.execute(request);

        AssertionUtil.softAssert(softly -> {
            softly.assertThat(response.getStatusCode()).isEqualTo(200);
            softly.assertThat(response.getBody()).doesNotContain("\"errors\"");
        });
        attachToAllure("GraphQL Response", response.getBody());
    }

    @Test(groups = {"regression"})
    @Story("List Users via GraphQL")
    @Severity(SeverityLevel.NORMAL)
    @Description("Verify that all users can be listed via a GraphQL query")
    public void testListUsers_graphqlQuery_returns200() {
        GraphQLRequest request = GraphQLQueryBuilder.query("ListUsers")
                .onType("users")
                .field("id")
                .field("name")
                .field("email")
                .build();

        ApiResponse response = gqlClient.execute(request);

        AssertionUtil.assertStatusCode(response, 200);
        attachToAllure("GraphQL Response", response.getBody());
    }

    @Test(groups = {"regression"})
    @Story("Create User via GraphQL Mutation")
    @Severity(SeverityLevel.CRITICAL)
    @Description("Verify that a user can be created via a GraphQL mutation")
    public void testCreateUser_graphqlMutation_returns200() {
        GraphQLRequest request = GraphQLQueryBuilder.mutation("CreateUser")
                .onType("createUser")
                .field("id")
                .field("name")
                .field("email")
                .variable("name", "String!", "GraphQL Test User")
                .variable("email", "String!", "gql_" + System.currentTimeMillis() + "@example.com")
                .variable("role", "String!", "user")
                .build();

        attachToAllure("GraphQL Mutation", request.getQuery());

        ApiResponse response = gqlClient.execute(request);
        AssertionUtil.assertStatusCode(response, 200);

        // GraphQL errors are returned with HTTP 200, so check body too
        AssertionUtil.softAssert(softly ->
                softly.assertThat(response.getBody()).doesNotContain("\"errors\""));
        attachToAllure("GraphQL Response", response.getBody());
    }

    @Test(groups = {"regression"})
    @Story("Raw GraphQL Query")
    @Severity(SeverityLevel.NORMAL)
    @Description("Verify that a raw GraphQL query string can be executed directly")
    public void testRawGraphQLQuery_returns200() {
        GraphQLRequest request = GraphQLRequest.builder()
                .query("{ users { id name email } }")
                .operationName(null)
                .build();

        ApiResponse response = gqlClient.execute(request);
        AssertionUtil.assertStatusCode(response, 200);
        attachToAllure("Raw Query Response", response.getBody());
    }

    @Test(groups = {"regression"})
    @Story("GraphQL Error Handling")
    @Severity(SeverityLevel.NORMAL)
    @Description("Verify that GraphQL syntax errors are handled and return an error response")
    public void testInvalidQuery_graphqlError_handledGracefully() {
        GraphQLRequest request = GraphQLRequest.builder()
                .query("{ invalidQuery !@#$ }")
                .build();

        ApiResponse response = gqlClient.execute(request);
        // GraphQL servers typically return HTTP 200 with an "errors" field for query errors
        AssertionUtil.softAssert(softly ->
                softly.assertThat(response.getStatusCode()).isIn(200, 400));
        attachToAllure("Error Response", response.getBody());
    }
}
