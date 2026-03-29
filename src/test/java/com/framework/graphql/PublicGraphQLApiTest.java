package com.framework.graphql;

import com.framework.base.BaseTest;
import com.framework.client.ApiResponse;
import com.framework.client.graphql.GraphQLClient;
import com.framework.client.graphql.GraphQLQueryBuilder;
import com.framework.client.graphql.GraphQLRequest;
import com.framework.util.AssertionUtil;
import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.core.WireMockConfiguration;
import io.qameta.allure.*;
import org.assertj.core.api.Assertions;
import org.testng.annotations.AfterClass;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

import static com.github.tomakehurst.wiremock.client.WireMock.*;

/**
 * Sample GraphQL API tests using a local WireMock server that simulates a
 * Rick-and-Morty-style GraphQL API.
 *
 * <p>Covers all common GraphQL operation types and assertion conditions:
 * <ul>
 *   <li>Simple query (single resource by ID)</li>
 *   <li>Query with variable</li>
 *   <li>List query (paginated)</li>
 *   <li>Query with filter argument</li>
 *   <li>Query with multiple top-level fields</li>
 *   <li>Query using field aliasing</li>
 *   <li>Introspection query</li>
 *   <li>Invalid query — error field present in response</li>
 *   <li>Data-driven query (DataProvider)</li>
 *   <li>GraphQLQueryBuilder-built query</li>
 *   <li>Response-time SLA assertion</li>
 *   <li>Soft assertions</li>
 * </ul>
 */
@Epic("Public API Samples")
@Feature("GraphQL API - All Operation Types")
public class PublicGraphQLApiTest extends BaseTest {

    private WireMockServer wireMock;
    private GraphQLClient gqlClient;

    @BeforeClass
    public void startWireMock() {
        wireMock = new WireMockServer(
                WireMockConfiguration.wireMockConfig().dynamicPort());
        wireMock.start();
        String graphqlUrl = "http://localhost:" + wireMock.port() + "/graphql";
        gqlClient = GraphQLClient.builder()
                .graphqlUrl(graphqlUrl)
                .withLogging()
                .build();
        log.info("WireMock GraphQL server started on port {}", wireMock.port());
        registerStubs();
    }

    @AfterClass(alwaysRun = true)
    public void stopWireMock() {
        if (wireMock != null && wireMock.isRunning()) {
            wireMock.stop();
        }
    }

    /** Register all WireMock GraphQL stubs. */
    private void registerStubs() {
        // Single character by ID — matched by unique field "gender" in this query only
        wireMock.stubFor(post(urlEqualTo("/graphql"))
                .withRequestBody(containing("gender"))
                .atPriority(1)
                .willReturn(okJson("""
                        {"data":{"character":{"id":"1","name":"Rick Sanchez","status":"Alive","species":"Human","gender":"Male"}}}""")));

        // Character with variable — matched by operation name "GetCharacter"
        wireMock.stubFor(post(urlEqualTo("/graphql"))
                .withRequestBody(containing("GetCharacter"))
                .atPriority(1)
                .willReturn(okJson("""
                        {"data":{"character":{"id":"2","name":"Morty Smith","origin":{"name":"Earth (C-137)"}}}}""")));

        // Paginated character list — matched by "prev" which is unique to this query
        wireMock.stubFor(post(urlEqualTo("/graphql"))
                .withRequestBody(containing("prev"))
                .atPriority(1)
                .willReturn(okJson("""
                        {"data":{"characters":{"info":{"count":826,"pages":42,"next":2,"prev":null},
                        "results":[{"id":"1","name":"Rick Sanchez","status":"Alive"},
                        {"id":"2","name":"Morty Smith","status":"Alive"}]}}}""")));

        // Filter characters — matched by operation name "FilterCharacters"
        wireMock.stubFor(post(urlEqualTo("/graphql"))
                .withRequestBody(containing("FilterCharacters"))
                .atPriority(1)
                .willReturn(okJson("""
                        {"data":{"characters":{"results":[
                        {"id":"1","name":"Rick Sanchez","status":"Alive","species":"Human"},
                        {"id":"2","name":"Morty Smith","status":"Alive","species":"Human"}]}}}""")));

        // Multiple top-level fields — matched by "episodes(page: 1)" unique to this query
        wireMock.stubFor(post(urlEqualTo("/graphql"))
                .withRequestBody(containing("episodes(page: 1)"))
                .atPriority(1)
                .willReturn(okJson("""
                        {"data":{
                          "characters":{"info":{"count":826}},
                          "locations":{"info":{"count":126}},
                          "episodes":{"info":{"count":51}}}}""")));

        // Aliased query — matched by "firstChar" alias which is unique
        wireMock.stubFor(post(urlEqualTo("/graphql"))
                .withRequestBody(containing("firstChar"))
                .atPriority(1)
                .willReturn(okJson("""
                        {"data":{
                          "firstChar":{"id":"1","name":"Rick Sanchez"},
                          "secondChar":{"id":"2","name":"Morty Smith"}}}""")));

        // Introspection — matched by "__schema"
        wireMock.stubFor(post(urlEqualTo("/graphql"))
                .withRequestBody(containing("__schema"))
                .atPriority(1)
                .willReturn(okJson("""
                        {"data":{"__schema":{"types":[
                          {"name":"Query"},{"name":"Character"},{"name":"Location"},{"name":"Episode"}
                        ]}}}""")));

        // Location by ID — matched by "location(id: 1)"
        wireMock.stubFor(post(urlEqualTo("/graphql"))
                .withRequestBody(containing("location(id: 1)"))
                .atPriority(1)
                .willReturn(okJson("""
                        {"data":{"location":{"id":"1","name":"Earth (C-137)","type":"Planet","dimension":"Dimension C-137"}}}""")));

        // Episode by ID — matched by "episode(id: 1)"
        wireMock.stubFor(post(urlEqualTo("/graphql"))
                .withRequestBody(containing("episode(id: 1)"))
                .atPriority(1)
                .willReturn(okJson("""
                        {"data":{"episode":{"id":"1","name":"Pilot","air_date":"December 2, 2013","episode":"S01E01"}}}""")));

        // Invalid / unknown field query — matched by "thisFieldDoesNotExist"
        wireMock.stubFor(post(urlEqualTo("/graphql"))
                .withRequestBody(containing("thisFieldDoesNotExist"))
                .atPriority(1)
                .willReturn(okJson("""
                        {"errors":[{"message":"Cannot query field 'thisFieldDoesNotExist' on type 'Query'.","locations":[{"line":1,"column":3}]}]}""")));

        // QueryBuilder query — matched by operation name "GetCharacterFields"
        wireMock.stubFor(post(urlEqualTo("/graphql"))
                .withRequestBody(containing("GetCharacterFields"))
                .atPriority(1)
                .willReturn(okJson("""
                        {"data":{"character":{"id":"3","name":"Summer Smith","status":"Alive","species":"Human"}}}""")));

        // Data-driven character queries (ids 1-5) — low priority (10) so specific stubs win
        for (int id = 1; id <= 5; id++) {
            wireMock.stubFor(post(urlEqualTo("/graphql"))
                    .withRequestBody(containing("character(id: " + id + ")"))
                    .atPriority(10)
                    .willReturn(okJson(String.format(
                            "{\"data\":{\"character\":{\"id\":\"%d\",\"name\":\"Character %d\"}}}", id, id))));
        }
    }

    // ==================== Simple query (single resource by ID) ====================

    @Test(groups = {"smoke", "regression"})
    @Story("Query - Single Character by ID")
    @Severity(SeverityLevel.CRITICAL)
    @Description("Query a single character by ID=1 and verify the returned fields")
    public void testGetCharacterById_returns200WithExpectedFields() {
        GraphQLRequest request = GraphQLRequest.builder()
                .query("{ character(id: 1) { id name status species gender } }")
                .build();

        ApiResponse response = gqlClient.execute(request);

        AssertionUtil.softAssert(softly -> {
            softly.assertThat(response.getStatusCode()).isEqualTo(200);
            softly.assertThat(response.getBody()).doesNotContain("\"errors\"");
            softly.assertThat(response.getBody()).contains("\"id\":\"1\"");
            softly.assertThat(response.getBody()).contains("\"name\"");
            softly.assertThat(response.getBody()).contains("\"status\"");
        });
        attachToAllure("Character Query Response", response.getBody());
    }

    // ==================== Query with variable ====================

    @Test(groups = {"smoke", "regression"})
    @Story("Query - Character with Variable")
    @Severity(SeverityLevel.CRITICAL)
    @Description("Query a character using a typed GraphQL variable for the ID")
    public void testGetCharacterByVariable_returns200() {
        GraphQLRequest request = GraphQLRequest.builder()
                .query("query GetCharacter($id: ID!) { character(id: $id) { id name origin { name } } }")
                .variables(java.util.Map.of("id", "2"))
                .operationName("GetCharacter")
                .build();

        ApiResponse response = gqlClient.execute(request);

        AssertionUtil.assertStatusCode(response, 200);
        Assertions.assertThat(response.getBody()).doesNotContain("\"errors\"");
        Assertions.assertThat(response.getBody()).contains("\"id\":\"2\"");
        attachToAllure("Variable Query Response", response.getBody());
    }

    // ==================== List query with pagination ====================

    @Test(groups = {"regression"})
    @Story("Query - Paginated Character List")
    @Severity(SeverityLevel.NORMAL)
    @Description("Query the characters list with page argument and verify pagination info")
    public void testListCharacters_paginated_returns200WithPageInfo() {
        GraphQLRequest request = GraphQLRequest.builder()
                .query("""
                        query {
                          characters(page: 1) {
                            info { count pages next prev }
                            results { id name status }
                          }
                        }
                        """)
                .build();

        ApiResponse response = gqlClient.execute(request);

        AssertionUtil.assertStatusCode(response, 200);
        AssertionUtil.assertBodyNotEmpty(response);
        Assertions.assertThat(response.getBody()).contains("\"count\"");
        Assertions.assertThat(response.getBody()).contains("\"pages\"");
        Assertions.assertThat(response.getBody()).contains("\"results\"");
        attachToAllure("Paginated Characters Response", response.getBody());
    }

    // ==================== Query with filter argument ====================

    @Test(groups = {"regression"})
    @Story("Query - Filter Characters")
    @Severity(SeverityLevel.NORMAL)
    @Description("Filter characters by status=Alive and species=Human")
    public void testFilterCharacters_byStatusAndSpecies_returnsFiltered() {
        GraphQLRequest request = GraphQLRequest.builder()
                .query("""
                        query FilterCharacters($filter: FilterCharacter) {
                          characters(filter: $filter) {
                            results { id name status species }
                          }
                        }
                        """)
                .variables(java.util.Map.of("filter",
                        java.util.Map.of("status", "Alive", "species", "Human")))
                .operationName("FilterCharacters")
                .build();

        ApiResponse response = gqlClient.execute(request);

        AssertionUtil.assertStatusCode(response, 200);
        Assertions.assertThat(response.getBody()).doesNotContain("\"errors\"");
        Assertions.assertThat(response.getBody()).contains("\"status\":\"Alive\"");
        attachToAllure("Filtered Characters Response", response.getBody());
    }

    // ==================== Query multiple top-level fields ====================

    @Test(groups = {"regression"})
    @Story("Query - Multiple Top-Level Fields")
    @Severity(SeverityLevel.NORMAL)
    @Description("Single query that fetches characters, locations and episodes together")
    public void testMultipleTopLevelFields_returnsCombinedData() {
        GraphQLRequest request = GraphQLRequest.builder()
                .query("""
                        query {
                          characters(page: 1) { info { count } }
                          locations(page: 1)  { info { count } }
                          episodes(page: 1)   { info { count } }
                        }
                        """)
                .build();

        ApiResponse response = gqlClient.execute(request);

        AssertionUtil.assertStatusCode(response, 200);
        Assertions.assertThat(response.getBody()).contains("\"characters\"");
        Assertions.assertThat(response.getBody()).contains("\"locations\"");
        Assertions.assertThat(response.getBody()).contains("\"episodes\"");
        attachToAllure("Multi-field Query Response", response.getBody());
    }

    // ==================== Query with alias ====================

    @Test(groups = {"regression"})
    @Story("Query - Field Aliasing")
    @Severity(SeverityLevel.MINOR)
    @Description("Use field aliases to rename the results of two character lookups")
    public void testAliasedFields_returnsBothAliases() {
        GraphQLRequest request = GraphQLRequest.builder()
                .query("""
                        {
                          firstChar:  character(id: 1) { id name }
                          secondChar: character(id: 2) { id name }
                        }
                        """)
                .build();

        ApiResponse response = gqlClient.execute(request);

        AssertionUtil.assertStatusCode(response, 200);
        Assertions.assertThat(response.getBody()).contains("\"firstChar\"");
        Assertions.assertThat(response.getBody()).contains("\"secondChar\"");
        attachToAllure("Aliased Query Response", response.getBody());
    }

    // ==================== Introspection query ====================

    @Test(groups = {"regression"})
    @Story("Query - Introspection")
    @Severity(SeverityLevel.MINOR)
    @Description("Introspection query fetches schema type information from the server")
    public void testIntrospectionQuery_returnsSchemaTypes() {
        GraphQLRequest request = GraphQLRequest.builder()
                .query("{ __schema { types { name } } }")
                .build();

        ApiResponse response = gqlClient.execute(request);

        AssertionUtil.assertStatusCode(response, 200);
        Assertions.assertThat(response.getBody()).contains("\"__schema\"");
        Assertions.assertThat(response.getBody()).contains("\"types\"");
        attachToAllure("Introspection Response", response.getBody());
    }

    // ==================== Locations query ====================

    @Test(groups = {"regression"})
    @Story("Query - Location by ID")
    @Severity(SeverityLevel.NORMAL)
    @Description("Query a location by ID and verify name, type and dimension")
    public void testGetLocationById_returns200WithDetails() {
        GraphQLRequest request = GraphQLRequest.builder()
                .query("{ location(id: 1) { id name type dimension } }")
                .build();

        ApiResponse response = gqlClient.execute(request);

        AssertionUtil.assertStatusCode(response, 200);
        Assertions.assertThat(response.getBody()).doesNotContain("\"errors\"");
        Assertions.assertThat(response.getBody()).contains("\"name\"");
        Assertions.assertThat(response.getBody()).contains("\"dimension\"");
        attachToAllure("Location Query Response", response.getBody());
    }

    // ==================== Episodes query ====================

    @Test(groups = {"regression"})
    @Story("Query - Episode by ID")
    @Severity(SeverityLevel.NORMAL)
    @Description("Query an episode by ID and verify episode fields")
    public void testGetEpisodeById_returns200WithEpisodeFields() {
        GraphQLRequest request = GraphQLRequest.builder()
                .query("{ episode(id: 1) { id name air_date episode } }")
                .build();

        ApiResponse response = gqlClient.execute(request);

        AssertionUtil.assertStatusCode(response, 200);
        Assertions.assertThat(response.getBody()).contains("\"air_date\"");
        Assertions.assertThat(response.getBody()).contains("\"episode\"");
        attachToAllure("Episode Query Response", response.getBody());
    }

    // ==================== Invalid query — error handling ====================

    @Test(groups = {"regression"})
    @Story("Query - Invalid Syntax Error Handling")
    @Severity(SeverityLevel.NORMAL)
    @Description("An invalid GraphQL query should return HTTP 200 with an errors field in the body")
    public void testInvalidQuery_graphqlErrorFieldPresent() {
        GraphQLRequest request = GraphQLRequest.builder()
                .query("{ thisFieldDoesNotExist { bogus } }")
                .build();

        ApiResponse response = gqlClient.execute(request);

        Assertions.assertThat(response.getStatusCode()).isIn(200, 400);
        Assertions.assertThat(response.getBody()).contains("errors");
        attachToAllure("Error Response", response.getBody());
    }

    // ==================== Data-driven character queries ====================

    @Test(groups = {"regression"}, dataProvider = "characterIds")
    @Story("Query - Data-Driven Character Lookup")
    @Severity(SeverityLevel.NORMAL)
    @Description("Data-driven test: queries multiple character IDs and asserts each returns a name")
    public void testGetCharacter_dataProvider_eachIdReturnsName(int characterId) {
        GraphQLRequest request = GraphQLRequest.builder()
                .query(String.format("{ character(id: %d) { id name } }", characterId))
                .build();

        ApiResponse response = gqlClient.execute(request);

        AssertionUtil.assertStatusCode(response, 200);
        Assertions.assertThat(response.getBody())
                .doesNotContain("\"errors\"")
                .contains(String.valueOf(characterId));
        attachToAllure("DataProvider Query (id=" + characterId + ")", response.getBody());
    }

    @DataProvider(name = "characterIds")
    public Object[][] characterIds() {
        return new Object[][] {{1}, {2}, {3}, {4}, {5}};
    }

    // ==================== QueryBuilder-based query ====================

    @Test(groups = {"smoke", "regression"})
    @Story("Query - Built with GraphQLQueryBuilder")
    @Severity(SeverityLevel.NORMAL)
    @Description("Use the framework GraphQLQueryBuilder to construct a character query")
    public void testQueryBuilder_buildsAndExecutesCharacterQuery() {
        GraphQLRequest request = GraphQLQueryBuilder.query("GetCharacterFields")
                .onType("character(id: 3)")
                .field("id")
                .field("name")
                .field("status")
                .field("species")
                .build();

        ApiResponse response = gqlClient.execute(request);

        AssertionUtil.assertStatusCode(response, 200);
        Assertions.assertThat(response.getBody()).doesNotContain("\"errors\"");
        attachToAllure("QueryBuilder Response", response.getBody());
    }

    // ==================== Response time assertion ====================

    @Test(groups = {"regression"})
    @Story("Query - Response Time SLA")
    @Severity(SeverityLevel.MINOR)
    @Description("GraphQL query must respond within 5 seconds (local WireMock)")
    public void testCharacterQuery_responseTimeWithinSla() {
        GraphQLRequest request = GraphQLRequest.builder()
                .query("{ character(id: 1) { id name } }")
                .build();

        ApiResponse response = gqlClient.execute(request);

        AssertionUtil.assertStatusCode(response, 200);
        AssertionUtil.assertResponseTimeBelow(response, 5000);
        attachToAllure("Response Time (ms)", String.valueOf(response.getResponseTimeMs()));
    }
}
