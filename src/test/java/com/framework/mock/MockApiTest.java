package com.framework.mock;

import com.framework.base.BaseTest;
import com.framework.client.ApiResponse;
import com.framework.client.ClientFactory;
import com.framework.client.rest.RestClient;
import com.framework.util.AssertionUtil;
import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.core.WireMockConfiguration;
import io.qameta.allure.*;
import org.testng.annotations.AfterClass;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;

import java.util.Map;

import static com.github.tomakehurst.wiremock.client.WireMock.*;

/**
 * Mock API tests using WireMock.
 *
 * <p>Demonstrates:
 * <ul>
 *   <li>Starting a WireMock server for isolated testing</li>
 *   <li>Loading stubs from classpath mappings</li>
 *   <li>Programmatically defining stubs</li>
 *   <li>Dynamic response templating</li>
 *   <li>Testing without a real backend</li>
 * </ul>
 */
@Epic("Mock Testing")
@Feature("WireMock - User API")
public class MockApiTest extends BaseTest {

    private WireMockServer wireMockServer;
    private RestClient mockRestClient;

    @BeforeClass
    public void setUpWireMock() {
        wireMockServer = new WireMockServer(
                WireMockConfiguration.wireMockConfig()
                        .dynamicPort()
                        .usingFilesUnderClasspath("wiremock")
        );
        wireMockServer.start();
        log.info("WireMock started on port: {}", wireMockServer.port());

        mockRestClient = RestClient.builder()
                .baseUrl("http://localhost:" + wireMockServer.port())
                .withLogging()
                .build();
    }

    @AfterClass(alwaysRun = true)
    public void tearDownWireMock() {
        if (wireMockServer != null && wireMockServer.isRunning()) {
            wireMockServer.stop();
            log.info("WireMock stopped");
        }
    }

    @Test(groups = {"smoke", "mock"})
    @Story("Get User - Mock")
    @Severity(SeverityLevel.CRITICAL)
    @Description("Verify GET /users/1 returns mocked user data from WireMock stub (classpath mapping)")
    public void testGetUser_withClasspathStub_returns200() {
        ApiResponse response = mockRestClient.get("/users/1", Map.of());

        AssertionUtil.softAssert(softly -> {
            softly.assertThat(response.getStatusCode()).isEqualTo(200);
            softly.assertThat(response.getBody()).contains("Alice Johnson");
            softly.assertThat(response.getBody()).contains("alice@example.com");
        });
        attachToAllure("Mocked Response", response.getBody());
        log.info("Mock test GET /users/1 passed");
    }

    @Test(groups = {"smoke", "mock"})
    @Story("List Users - Mock")
    @Severity(SeverityLevel.NORMAL)
    @Description("Verify GET /users returns mocked list of users from WireMock stub")
    public void testListUsers_withClasspathStub_returns200() {
        ApiResponse response = mockRestClient.get("/users", Map.of());

        AssertionUtil.softAssert(softly -> {
            softly.assertThat(response.getStatusCode()).isEqualTo(200);
            softly.assertThat(response.getBody()).contains("Bob Smith");
        });
        attachToAllure("Mocked List Response", response.getBody());
    }

    @Test(groups = {"mock"})
    @Story("User Not Found - Mock")
    @Severity(SeverityLevel.NORMAL)
    @Description("Verify GET /users/999 returns mocked 404 error from WireMock stub")
    public void testGetUser_notFound_returns404() {
        ApiResponse response = mockRestClient.get("/users/999", Map.of());

        AssertionUtil.softAssert(softly -> {
            softly.assertThat(response.getStatusCode()).isEqualTo(404);
            softly.assertThat(response.getBody()).contains("User not found");
        });
        attachToAllure("404 Response", response.getBody());
    }

    @Test(groups = {"mock"})
    @Story("Programmatic Stub - Mock")
    @Severity(SeverityLevel.NORMAL)
    @Description("Verify that a programmatically defined WireMock stub works correctly")
    public void testGetUser_withProgrammaticStub_returns200() {
        // Define a stub programmatically
        wireMockServer.stubFor(
                get(urlEqualTo("/users/42"))
                        .willReturn(aResponse()
                                .withStatus(200)
                                .withHeader("Content-Type", "application/json")
                                .withBody("""
                                        {
                                          "id": "42",
                                          "name": "Programmatic User",
                                          "email": "prog@example.com",
                                          "role": "user",
                                          "active": true
                                        }
                                        """))
        );

        ApiResponse response = mockRestClient.get("/users/42", Map.of());

        AssertionUtil.softAssert(softly -> {
            softly.assertThat(response.getStatusCode()).isEqualTo(200);
            softly.assertThat(response.getBody()).contains("Programmatic User");
        });
        attachToAllure("Programmatic Stub Response", response.getBody());
    }

    @Test(groups = {"mock"})
    @Story("Server Error Simulation - Mock")
    @Severity(SeverityLevel.NORMAL)
    @Description("Verify that the system handles a simulated 500 server error correctly")
    public void testServerError_returns500() {
        wireMockServer.stubFor(
                get(urlEqualTo("/users/error"))
                        .willReturn(serverError()
                                .withHeader("Content-Type", "application/json")
                                .withBody("""
                                        {"error": "Internal Server Error", "code": 500}
                                        """))
        );

        ApiResponse response = mockRestClient.get("/users/error", Map.of());
        AssertionUtil.assertStatusCode(response, 500);
        attachToAllure("Server Error Response", response.getBody());
    }

    @Test(groups = {"mock"})
    @Story("Rate Limiting Simulation - Mock")
    @Severity(SeverityLevel.NORMAL)
    @Description("Verify that a 429 rate-limit response is handled gracefully")
    public void testRateLimiting_returns429() {
        wireMockServer.stubFor(
                get(urlPathMatching("/users/rate-limited"))
                        .willReturn(aResponse()
                                .withStatus(429)
                                .withHeader("Content-Type", "application/json")
                                .withHeader("Retry-After", "60")
                                .withBody("""
                                        {"error": "Too Many Requests", "retryAfter": 60}
                                        """))
        );

        ApiResponse response = mockRestClient.get("/users/rate-limited", Map.of());

        AssertionUtil.softAssert(softly -> {
            softly.assertThat(response.getStatusCode()).isEqualTo(429);
            softly.assertThat(response.getBody()).contains("Too Many Requests");
        });
        AssertionUtil.assertHeaderPresent(response, "Retry-After");
        attachToAllure("Rate Limit Response", response.getBody());
    }

    @Test(groups = {"mock"})
    @Story("Verify Mock Interactions")
    @Severity(SeverityLevel.NORMAL)
    @Description("Verify that WireMock received the expected number of requests")
    public void testVerifyMockInteractions() {
        // Make a request
        wireMockServer.stubFor(
                get(urlEqualTo("/users/verify"))
                        .willReturn(ok().withBody("{\"id\": \"verify\"}"))
        );

        mockRestClient.get("/users/verify", Map.of());
        mockRestClient.get("/users/verify", Map.of());

        // Verify the stub was called exactly twice
        wireMockServer.verify(2, getRequestedFor(urlEqualTo("/users/verify")));
        log.info("Interaction verification passed — stub called 2 times");
    }
}
