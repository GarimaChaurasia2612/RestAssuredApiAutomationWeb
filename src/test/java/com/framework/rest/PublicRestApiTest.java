package com.framework.rest;

import com.framework.base.BaseTest;
import com.framework.client.ApiResponse;
import com.framework.client.rest.RestClient;
import com.framework.util.AssertionUtil;
import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.core.WireMockConfiguration;
import io.qameta.allure.*;
import io.restassured.http.ContentType;
import org.assertj.core.api.Assertions;
import org.testng.annotations.AfterClass;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

import java.util.Map;

import static com.github.tomakehurst.wiremock.client.WireMock.*;
import static io.restassured.RestAssured.given;

/**
 * Sample REST API tests using a local WireMock server that simulates a
 * JSONPlaceholder-style public REST API.
 *
 * <p>Covers all HTTP request types and a variety of assertion conditions:
 * <ul>
 *   <li>GET list, GET by ID, GET with query params, GET not-found (404)</li>
 *   <li>POST create (201), PUT full update (200), PATCH partial update (200)</li>
 *   <li>DELETE resource (200)</li>
 *   <li>401 Unauthorized and 500 Server Error responses</li>
 *   <li>Response-time SLA assertion</li>
 *   <li>Response header assertions</li>
 *   <li>Nested JSON field assertions</li>
 *   <li>Soft assertions</li>
 *   <li>Data-driven (DataProvider)</li>
 * </ul>
 */
@Epic("Public API Samples")
@Feature("REST API - All Request Types")
public class PublicRestApiTest extends BaseTest {

    private WireMockServer wireMock;
    private RestClient client;
    private String baseUrl;

    @BeforeClass
    public void startWireMock() {
        wireMock = new WireMockServer(
                WireMockConfiguration.wireMockConfig().dynamicPort());
        wireMock.start();
        baseUrl = "http://localhost:" + wireMock.port();
        client = RestClient.builder().baseUrl(baseUrl).withLogging().build();
        log.info("WireMock started on port {}", wireMock.port());
        registerStubs();
    }

    @AfterClass(alwaysRun = true)
    public void stopWireMock() {
        if (wireMock != null && wireMock.isRunning()) {
            wireMock.stop();
        }
    }

    /** Register all WireMock stubs up-front so parallel tests are deterministic. */
    private void registerStubs() {
        // GET /posts  — full list
        wireMock.stubFor(get(urlEqualTo("/posts"))
                .willReturn(aResponse().withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody("""
                                [
                                  {"id":1,"userId":1,"title":"Post One","body":"Body one"},
                                  {"id":2,"userId":1,"title":"Post Two","body":"Body two"},
                                  {"id":3,"userId":2,"title":"Post Three","body":"Body three"}
                                ]""")));

        // GET /posts?userId=1  — filtered list
        wireMock.stubFor(get(urlPathEqualTo("/posts"))
                .withQueryParam("userId", equalTo("1"))
                .willReturn(aResponse().withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody("""
                                [
                                  {"id":1,"userId":1,"title":"Post One","body":"Body one"},
                                  {"id":2,"userId":1,"title":"Post Two","body":"Body two"}
                                ]""")));

        // GET /posts/1  — single post
        wireMock.stubFor(get(urlEqualTo("/posts/1"))
                .willReturn(aResponse().withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody("""
                                {"id":1,"userId":1,"title":"Post One","body":"Body one"}""")));

        // GET /posts/9999  — not found
        wireMock.stubFor(get(urlEqualTo("/posts/9999"))
                .willReturn(aResponse().withStatus(404)
                        .withHeader("Content-Type", "application/json")
                        .withBody("{}")));

        // POST /posts  — create (201)
        wireMock.stubFor(post(urlEqualTo("/posts"))
                .willReturn(aResponse().withStatus(201)
                        .withHeader("Content-Type", "application/json")
                        .withBody("""
                                {"id":101,"userId":1,"title":"Test Post Title","body":"This is a test post body"}""")));

        // PUT /posts/1  — full update
        wireMock.stubFor(put(urlEqualTo("/posts/1"))
                .willReturn(aResponse().withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody("""
                                {"id":1,"userId":1,"title":"Updated Title","body":"Updated body content"}""")));

        // PATCH /posts/1  — partial update
        wireMock.stubFor(patch(urlEqualTo("/posts/1"))
                .willReturn(aResponse().withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody("""
                                {"id":1,"userId":1,"title":"Patched Title Only","body":"Body one"}""")));

        // DELETE /posts/1  — delete
        wireMock.stubFor(delete(urlEqualTo("/posts/1"))
                .willReturn(aResponse().withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody("{}")));

        // GET /photos?_limit=5&_page=1  — paginated
        wireMock.stubFor(get(urlPathEqualTo("/photos"))
                .withQueryParam("_limit", equalTo("5"))
                .withQueryParam("_page", equalTo("1"))
                .willReturn(aResponse().withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody("""
                                [
                                  {"id":1,"albumId":1,"title":"Photo 1"},
                                  {"id":2,"albumId":1,"title":"Photo 2"},
                                  {"id":3,"albumId":1,"title":"Photo 3"},
                                  {"id":4,"albumId":1,"title":"Photo 4"},
                                  {"id":5,"albumId":1,"title":"Photo 5"}
                                ]""")));

        // GET /comments?postId=1
        wireMock.stubFor(get(urlPathEqualTo("/comments"))
                .withQueryParam("postId", equalTo("1"))
                .willReturn(aResponse().withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody("""
                                [
                                  {"id":1,"postId":1,"name":"Comment One","email":"a@example.com","body":"Great post"},
                                  {"id":2,"postId":1,"name":"Comment Two","email":"b@example.com","body":"Nice"}
                                ]""")));

        // GET /todos?completed=true
        wireMock.stubFor(get(urlPathEqualTo("/todos"))
                .withQueryParam("completed", equalTo("true"))
                .willReturn(aResponse().withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody("""
                                [
                                  {"id":1,"userId":1,"title":"Buy milk","completed":true},
                                  {"id":2,"userId":1,"title":"Read book","completed":true}
                                ]""")));

        // GET /users  — user list
        wireMock.stubFor(get(urlEqualTo("/users"))
                .willReturn(aResponse().withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody("""
                                [
                                  {"id":1,"name":"Leanne Graham","email":"sincere@april.biz",
                                   "address":{"street":"Kulas Light","city":"Gwenborough","zipcode":"92998-3874"},
                                   "company":{"name":"Romaguera-Crona"}},
                                  {"id":2,"name":"Ervin Howell","email":"shanna@melissa.tv",
                                   "address":{"street":"Victor Plains","city":"Wisokyburgh","zipcode":"90566-7771"},
                                   "company":{"name":"Deckow-Crist"}}
                                ]""")));

        // GET /users/1  — single user with nested objects
        wireMock.stubFor(get(urlEqualTo("/users/1"))
                .willReturn(aResponse().withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody("""
                                {"id":1,"name":"Leanne Graham","email":"sincere@april.biz",
                                 "address":{"street":"Kulas Light","city":"Gwenborough","zipcode":"92998-3874"},
                                 "company":{"name":"Romaguera-Crona"}}""")));

        // GET /albums  — albums list
        wireMock.stubFor(get(urlEqualTo("/albums"))
                .willReturn(aResponse().withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody("""
                                [
                                  {"id":1,"userId":1,"title":"Album One"},
                                  {"id":2,"userId":1,"title":"Album Two"}
                                ]""")));

        // GET /posts/unauthorized  — 401
        wireMock.stubFor(get(urlEqualTo("/posts/unauthorized"))
                .willReturn(aResponse().withStatus(401)
                        .withHeader("Content-Type", "application/json")
                        .withBody("{\"error\":\"Unauthorized\"}")));

        // GET /posts/error  — 500
        wireMock.stubFor(get(urlEqualTo("/posts/error"))
                .willReturn(serverError()
                        .withHeader("Content-Type", "application/json")
                        .withBody("{\"error\":\"Internal Server Error\",\"code\":500}")));

        // GET /posts/rate-limited  — 429
        wireMock.stubFor(get(urlEqualTo("/posts/rate-limited"))
                .willReturn(aResponse().withStatus(429)
                        .withHeader("Content-Type", "application/json")
                        .withHeader("Retry-After", "60")
                        .withBody("{\"error\":\"Too Many Requests\",\"retryAfter\":60}")));

        // DataProvider posts
        for (int i = 0; i < 3; i++) {
            final int idx = i + 1;
            wireMock.stubFor(post(urlEqualTo("/posts"))
                    .withRequestBody(containing("Data Post " + idx))
                    .willReturn(aResponse().withStatus(201)
                            .withHeader("Content-Type", "application/json")
                            .withBody(String.format(
                                    "{\"id\":%d,\"userId\":%d,\"title\":\"Data Post %d\",\"body\":\"Body %d\"}",
                                    100 + idx, idx, idx, idx))));
        }
    }

    // ==================== GET /posts — list ====================

    @Test(groups = {"smoke", "regression"})
    @Story("GET - List resources")
    @Severity(SeverityLevel.CRITICAL)
    @Description("GET /posts returns HTTP 200 with a non-empty JSON array")
    public void testGetAllPosts_returns200WithNonEmptyList() {
        ApiResponse response = client.get("/posts", Map.of());

        AssertionUtil.softAssert(softly -> {
            softly.assertThat(response.getStatusCode()).isEqualTo(200);
            softly.assertThat(response.getBody()).contains("Post One");
            softly.assertThat(response.getBody()).contains("Post Two");
        });
        AssertionUtil.assertBodyNotEmpty(response);
        attachToAllure("GET /posts response", response.getBody());
    }

    // ==================== GET /posts/{id} — by ID ====================

    @Test(groups = {"smoke", "regression"})
    @Story("GET - Resource by ID")
    @Severity(SeverityLevel.CRITICAL)
    @Description("GET /posts/1 returns HTTP 200 with the correct resource fields")
    public void testGetPostById_validId_returns200WithExpectedFields() {
        ApiResponse response = client.get("/posts/1", Map.of());

        AssertionUtil.softAssert(softly -> {
            softly.assertThat(response.getStatusCode()).isEqualTo(200);
            softly.assertThat(response.getBody()).contains("\"id\":1");
            softly.assertThat(response.getBody()).contains("\"title\":\"Post One\"");
        });
        attachToAllure("GET /posts/1", response.getBody());
    }

    // ==================== GET /posts/{id} — not found ====================

    @Test(groups = {"regression"})
    @Story("GET - Resource not found")
    @Severity(SeverityLevel.NORMAL)
    @Description("GET /posts/9999 returns HTTP 404 for a non-existent resource")
    public void testGetPostById_nonExistentId_returns404() {
        ApiResponse response = client.get("/posts/9999", Map.of());
        AssertionUtil.assertStatusCode(response, 404);
    }

    // ==================== GET /posts?userId=1 — query param filter ====================

    @Test(groups = {"smoke", "regression"})
    @Story("GET - Filter by query parameter")
    @Severity(SeverityLevel.NORMAL)
    @Description("GET /posts?userId=1 returns only posts belonging to userId=1")
    public void testGetPostsByUserId_queryParam_returnsFilteredList() {
        ApiResponse response = client.get("/posts", Map.of("userId", "1"));

        AssertionUtil.assertStatusCode(response, 200);
        Assertions.assertThat(response.getBody()).contains("\"userId\":1");
        Assertions.assertThat(response.getBody()).doesNotContain("\"userId\":2");
        attachToAllure("GET /posts?userId=1", response.getBody());
    }

    // ==================== GET /comments?postId=1 — related resources ====================

    @Test(groups = {"regression"})
    @Story("GET - Related resources via query param")
    @Severity(SeverityLevel.NORMAL)
    @Description("GET /comments?postId=1 returns comments for a specific post")
    public void testGetCommentsByPostId_returnsRelatedComments() {
        ApiResponse response = client.get("/comments", Map.of("postId", "1"));

        AssertionUtil.assertStatusCode(response, 200);
        Assertions.assertThat(response.getBody()).contains("\"postId\":1");
        Assertions.assertThat(response.getBody()).contains("email");
    }

    // ==================== GET /todos?completed=true — boolean query param ====================

    @Test(groups = {"regression"})
    @Story("GET - Boolean query parameter filter")
    @Severity(SeverityLevel.NORMAL)
    @Description("GET /todos?completed=true returns only completed todos")
    public void testGetTodos_completedFilter_returnsOnlyCompleted() {
        ApiResponse response = client.get("/todos", Map.of("completed", "true"));

        AssertionUtil.assertStatusCode(response, 200);
        Assertions.assertThat(response.getBody()).contains("\"completed\":true");
        Assertions.assertThat(response.getBody()).doesNotContain("\"completed\":false");
    }

    // ==================== POST /posts — create ====================

    @Test(groups = {"regression"})
    @Story("POST - Create resource")
    @Severity(SeverityLevel.CRITICAL)
    @Description("POST /posts creates a new post and returns HTTP 201 with the created resource")
    public void testCreatePost_validPayload_returns201WithCreatedResource() {
        String requestBody = """
                {
                  "title": "Test Post Title",
                  "body": "This is a test post body",
                  "userId": 1
                }
                """;

        ApiResponse response = client.post("/posts", requestBody);

        AssertionUtil.assertStatusCode(response, 201);
        Assertions.assertThat(response.getBody()).contains("\"id\":101");
        Assertions.assertThat(response.getBody()).contains("\"title\":\"Test Post Title\"");
        attachToAllure("POST /posts request", requestBody);
        attachToAllure("POST /posts response", response.getBody());
    }

    // ==================== PUT /posts/{id} — full update ====================

    @Test(groups = {"regression"})
    @Story("PUT - Full resource update")
    @Severity(SeverityLevel.NORMAL)
    @Description("PUT /posts/1 fully replaces the resource and returns HTTP 200")
    public void testUpdatePost_fullReplace_returns200() {
        String requestBody = """
                {
                  "id": 1,
                  "title": "Updated Title",
                  "body": "Updated body content",
                  "userId": 1
                }
                """;

        ApiResponse response = client.put("/posts/1", requestBody);

        AssertionUtil.assertStatusCode(response, 200);
        Assertions.assertThat(response.getBody()).contains("\"title\":\"Updated Title\"");
        attachToAllure("PUT /posts/1 response", response.getBody());
    }

    // ==================== PATCH /posts/{id} — partial update ====================

    @Test(groups = {"regression"})
    @Story("PATCH - Partial resource update")
    @Severity(SeverityLevel.NORMAL)
    @Description("PATCH /posts/1 partially updates the resource and returns HTTP 200")
    public void testPatchPost_partialUpdate_returns200() {
        String requestBody = "{\"title\": \"Patched Title Only\"}";

        // Use RestAssured's patch directly against the WireMock server
        io.restassured.response.Response raw = given()
                .contentType(ContentType.JSON)
                .accept(ContentType.JSON)
                .body(requestBody)
                .when()
                .patch(baseUrl + "/posts/1");

        Assertions.assertThat(raw.statusCode()).isEqualTo(200);
        Assertions.assertThat(raw.asString()).contains("Patched Title Only");
        attachToAllure("PATCH /posts/1 response", raw.asString());
    }

    // ==================== DELETE /posts/{id} — remove ====================

    @Test(groups = {"regression"})
    @Story("DELETE - Remove resource")
    @Severity(SeverityLevel.NORMAL)
    @Description("DELETE /posts/1 removes the resource and returns HTTP 200")
    public void testDeletePost_existingResource_returns200() {
        ApiResponse response = client.delete("/posts/1");
        AssertionUtil.assertStatusCode(response, 200);
    }

    // ==================== 401 Unauthorized ====================

    @Test(groups = {"regression"})
    @Story("GET - Unauthorized request")
    @Severity(SeverityLevel.NORMAL)
    @Description("GET /posts/unauthorized returns HTTP 401 Unauthorized")
    public void testGetPost_unauthorized_returns401() {
        ApiResponse response = client.get("/posts/unauthorized", Map.of());

        AssertionUtil.assertStatusCode(response, 401);
        Assertions.assertThat(response.getBody()).contains("Unauthorized");
        attachToAllure("401 Response", response.getBody());
    }

    // ==================== 500 Server Error ====================

    @Test(groups = {"regression"})
    @Story("GET - Server error response")
    @Severity(SeverityLevel.NORMAL)
    @Description("GET /posts/error returns HTTP 500 Internal Server Error")
    public void testGetPost_serverError_returns500() {
        ApiResponse response = client.get("/posts/error", Map.of());

        AssertionUtil.assertStatusCode(response, 500);
        Assertions.assertThat(response.getBody()).contains("Internal Server Error");
        attachToAllure("500 Response", response.getBody());
    }

    // ==================== 429 Rate Limiting ====================

    @Test(groups = {"regression"})
    @Story("GET - Rate-limited response")
    @Severity(SeverityLevel.MINOR)
    @Description("GET /posts/rate-limited returns HTTP 429 with a Retry-After header")
    public void testGetPost_rateLimited_returns429WithRetryAfterHeader() {
        ApiResponse response = client.get("/posts/rate-limited", Map.of());

        AssertionUtil.assertStatusCode(response, 429);
        AssertionUtil.assertHeaderPresent(response, "Retry-After");
        Assertions.assertThat(response.getBody()).contains("Too Many Requests");
        attachToAllure("429 Response", response.getBody());
    }

    // ==================== Response time SLA ====================

    @Test(groups = {"regression"})
    @Story("GET - Response time SLA")
    @Severity(SeverityLevel.MINOR)
    @Description("GET /posts/1 must respond within 5 seconds (local WireMock)")
    public void testGetPost_responseTimeIsWithinSla() {
        ApiResponse response = client.get("/posts/1", Map.of());

        AssertionUtil.assertStatusCode(response, 200);
        AssertionUtil.assertResponseTimeBelow(response, 5000);
        attachToAllure("Response Time (ms)", String.valueOf(response.getResponseTimeMs()));
    }

    // ==================== Content-Type header ====================

    @Test(groups = {"regression"})
    @Story("GET - Response headers")
    @Severity(SeverityLevel.MINOR)
    @Description("GET /posts/1 response must include Content-Type: application/json")
    public void testGetPost_responseIncludesContentTypeHeader() {
        ApiResponse response = client.get("/posts/1", Map.of());

        AssertionUtil.assertStatusCode(response, 200);
        AssertionUtil.assertHeaderValue(response, "Content-Type", "application/json");
    }

    // ==================== GET /users — different resource type ====================

    @Test(groups = {"smoke", "regression"})
    @Story("GET - Users resource")
    @Severity(SeverityLevel.NORMAL)
    @Description("GET /users returns user objects with required fields")
    public void testGetAllUsers_returnsUsersWithExpectedFields() {
        ApiResponse response = client.get("/users", Map.of());

        AssertionUtil.assertStatusCode(response, 200);
        Assertions.assertThat(response.getBody()).contains("\"name\"");
        Assertions.assertThat(response.getBody()).contains("\"email\"");
        Assertions.assertThat(response.getBody()).contains("\"address\"");
    }

    // ==================== GET /albums — nested resources ====================

    @Test(groups = {"regression"})
    @Story("GET - Nested resource albums")
    @Severity(SeverityLevel.NORMAL)
    @Description("GET /albums returns album list with userId and title fields")
    public void testGetAlbums_returnsAlbumsWithRequiredFields() {
        ApiResponse response = client.get("/albums", Map.of());

        AssertionUtil.assertStatusCode(response, 200);
        Assertions.assertThat(response.getBody()).contains("\"userId\"");
        Assertions.assertThat(response.getBody()).contains("\"title\"");
    }

    // ==================== Data-driven POST ====================

    @Test(groups = {"regression"}, dataProvider = "postPayloads")
    @Story("POST - Data-driven create")
    @Severity(SeverityLevel.NORMAL)
    @Description("Data-driven POST /posts with multiple payloads, each expects HTTP 201")
    public void testCreatePost_dataProvider_allReturn201(String title, String body, int userId) {
        String requestBody = String.format(
                "{\"title\":\"%s\",\"body\":\"%s\",\"userId\":%d}", title, body, userId);

        ApiResponse response = client.post("/posts", requestBody);

        AssertionUtil.assertStatusCode(response, 201);
        Assertions.assertThat(response.getBody()).contains(title);
        attachToAllure("DataProvider POST payload", requestBody);
    }

    @DataProvider(name = "postPayloads")
    public Object[][] postPayloads() {
        return new Object[][] {
            {"Data Post 1", "Body 1", 1},
            {"Data Post 2", "Body 2", 2},
            {"Data Post 3", "Body 3", 3},
        };
    }

    // ==================== Paginated photos ====================

    @Test(groups = {"regression"})
    @Story("GET - Paginated results")
    @Severity(SeverityLevel.MINOR)
    @Description("GET /photos with _limit=5 and _page=1 returns exactly 5 results")
    public void testGetPhotos_withPaginationParams_returnsLimitedResults() {
        ApiResponse response = client.get("/photos", Map.of("_limit", "5", "_page", "1"));

        AssertionUtil.assertStatusCode(response, 200);

        com.fasterxml.jackson.databind.ObjectMapper mapper = new com.fasterxml.jackson.databind.ObjectMapper();
        try {
            java.util.List<?> list = mapper.readValue(response.getBody(), java.util.List.class);
            Assertions.assertThat(list).hasSize(5);
        } catch (Exception e) {
            throw new RuntimeException("Failed to parse photos response", e);
        }
    }

    // ==================== Nested object assertions ====================

    @Test(groups = {"regression"})
    @Story("GET - Nested JSON object assertions")
    @Severity(SeverityLevel.MINOR)
    @Description("GET /users/1 returns user with nested address and company objects")
    public void testGetUser_returnsNestedAddressAndCompany() {
        ApiResponse response = client.get("/users/1", Map.of());

        AssertionUtil.assertStatusCode(response, 200);
        Assertions.assertThat(response.getBody()).contains("\"city\":\"Gwenborough\"");
        Assertions.assertThat(response.getBody()).contains("\"zipcode\"");
        Assertions.assertThat(response.getBody()).contains("\"company\"");
    }
}
