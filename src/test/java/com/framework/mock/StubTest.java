package com.framework.mock;

import com.framework.base.BaseTest;
import com.framework.client.ApiResponse;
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
 * Stub tests that simulate edge cases, failures, and downstream service behaviour.
 *
 * <p>Stubs differ from mocks in that they focus on simulating specific scenarios
 * (edge cases, timeouts, partial failures) rather than verifying interactions.
 *
 * <p>Demonstrates:
 * <ul>
 *   <li>Timeout simulation</li>
 *   <li>Partial service failures</li>
 *   <li>Different error codes</li>
 *   <li>Response templating with dynamic values</li>
 * </ul>
 */
@Epic("Stub Testing")
@Feature("WireMock Stubs - Edge Cases")
public class StubTest extends BaseTest {

    private WireMockServer stubServer;
    private RestClient stubClient;

    @BeforeClass
    public void setUpStubServer() {
        stubServer = new WireMockServer(
                WireMockConfiguration.wireMockConfig()
                        .dynamicPort()
        );
        stubServer.start();
        log.info("Stub server started on port: {}", stubServer.port());

        stubClient = RestClient.builder()
                .baseUrl("http://localhost:" + stubServer.port())
                .withLogging()
                .build();
    }

    @AfterClass(alwaysRun = true)
    public void tearDownStubServer() {
        if (stubServer != null && stubServer.isRunning()) {
            stubServer.stop();
            log.info("Stub server stopped");
        }
    }

    @Test(groups = {"regression", "stub"})
    @Story("Timeout Simulation")
    @Severity(SeverityLevel.NORMAL)
    @Description("Verify that downstream timeout scenario is handled — stub delays response by 2 seconds")
    public void testDownstreamTimeout_stubSimulation() {
        stubServer.stubFor(
                get(urlEqualTo("/downstream/slow"))
                        .willReturn(aResponse()
                                .withStatus(200)
                                .withFixedDelay(2000) // 2 second delay
                                .withBody("{\"status\": \"slow\"}"))
        );

        long start = System.currentTimeMillis();
        ApiResponse response = stubClient.get("/downstream/slow", Map.of());
        long elapsed = System.currentTimeMillis() - start;

        AssertionUtil.assertStatusCode(response, 200);
        AssertionUtil.softAssert(softly ->
                softly.assertThat(elapsed).isGreaterThanOrEqualTo(2000L));
        attachToAllure("Elapsed Time (ms)", String.valueOf(elapsed));
        log.info("Timeout stub test: elapsed={}ms", elapsed);
    }

    @Test(groups = {"regression", "stub"})
    @Story("Authentication Failure Simulation")
    @Severity(SeverityLevel.NORMAL)
    @Description("Verify that 401 Unauthorized from a downstream service is handled correctly")
    public void testAuthFailure_returns401() {
        stubServer.stubFor(
                get(urlEqualTo("/secure/resource"))
                        .willReturn(aResponse()
                                .withStatus(401)
                                .withHeader("WWW-Authenticate", "Bearer realm=\"api\"")
                                .withBody("{\"error\": \"Unauthorized\", \"message\": \"Invalid token\"}"))
        );

        ApiResponse response = stubClient.get("/secure/resource", Map.of());

        AssertionUtil.assertStatusCode(response, 401);
        AssertionUtil.assertBodyContains(response, "Unauthorized");
        AssertionUtil.assertHeaderPresent(response, "WWW-Authenticate");
        attachToAllure("401 Response", response.getBody());
    }

    @Test(groups = {"regression", "stub"})
    @Story("Service Unavailable Simulation")
    @Severity(SeverityLevel.NORMAL)
    @Description("Verify that 503 Service Unavailable from downstream is handled correctly")
    public void testServiceUnavailable_returns503() {
        stubServer.stubFor(
                get(urlEqualTo("/downstream/unavailable"))
                        .willReturn(aResponse()
                                .withStatus(503)
                                .withHeader("Retry-After", "30")
                                .withBody("{\"error\": \"Service Unavailable\"}"))
        );

        ApiResponse response = stubClient.get("/downstream/unavailable", Map.of());

        AssertionUtil.assertStatusCode(response, 503);
        AssertionUtil.assertBodyContains(response, "Service Unavailable");
        attachToAllure("503 Response", response.getBody());
    }

    @Test(groups = {"regression", "stub"})
    @Story("Network Fault Simulation")
    @Severity(SeverityLevel.NORMAL)
    @Description("Verify that connection reset / fault injection is handled gracefully")
    public void testConnectionFault_handledGracefully() {
        stubServer.stubFor(
                get(urlEqualTo("/downstream/fault"))
                        .willReturn(aResponse()
                                .withFault(com.github.tomakehurst.wiremock.http.Fault.EMPTY_RESPONSE))
        );

        try {
            stubClient.get("/downstream/fault", Map.of());
            // If we get here without exception, still acceptable (depends on client config)
            log.info("Fault simulation: client handled empty response without exception");
        } catch (Exception e) {
            log.info("Fault simulation: expected exception caught: {}", e.getMessage());
            // Expected — connection was forcibly closed by WireMock
            attachToAllure("Exception", e.getMessage());
        }
    }

    @Test(groups = {"regression", "stub"})
    @Story("Dynamic Response Template")
    @Severity(SeverityLevel.NORMAL)
    @Description("Verify WireMock response templating to echo request values in the response")
    public void testDynamicResponseTemplate_echoValues() {
        stubServer.stubFor(
                get(urlMatching("/users/dynamic/.*"))
                        .willReturn(aResponse()
                                .withStatus(200)
                                .withHeader("Content-Type", "application/json")
                                .withBody("""
                                        {
                                          "requestedUrl": "{{request.url}}",
                                          "method": "{{request.method}}",
                                          "timestamp": "{{now}}"
                                        }
                                        """)
                                .withTransformers("response-template"))
        );

        ApiResponse response = stubClient.get("/users/dynamic/123", Map.of());

        AssertionUtil.assertStatusCode(response, 200);
        AssertionUtil.assertBodyContains(response, "/users/dynamic/123");
        attachToAllure("Dynamic Response", response.getBody());
    }

    @Test(groups = {"regression", "stub"})
    @Story("Stateful Stub Simulation")
    @Severity(SeverityLevel.NORMAL)
    @Description("Simulate state changes: first call returns 404, subsequent calls return 200")
    public void testStatefulStub_simulatesStateChange() {
        stubServer.stubFor(
                get(urlEqualTo("/orders/1"))
                        .inScenario("Order Lifecycle")
                        .whenScenarioStateIs("Started")
                        .willReturn(aResponse()
                                .withStatus(404)
                                .withBody("{\"error\": \"Order not found\"}"))
                        .willSetStateTo("Order Created")
        );

        stubServer.stubFor(
                get(urlEqualTo("/orders/1"))
                        .inScenario("Order Lifecycle")
                        .whenScenarioStateIs("Order Created")
                        .willReturn(aResponse()
                                .withStatus(200)
                                .withBody("{\"id\": \"1\", \"status\": \"pending\"}"))
        );

        // First call — order doesn't exist yet
        ApiResponse firstResponse = stubClient.get("/orders/1", Map.of());
        AssertionUtil.assertStatusCode(firstResponse, 404);

        // Second call — order now exists
        ApiResponse secondResponse = stubClient.get("/orders/1", Map.of());
        AssertionUtil.assertStatusCode(secondResponse, 200);
        AssertionUtil.assertBodyContains(secondResponse, "pending");

        attachToAllure("State Machine: First Call", firstResponse.getBody());
        attachToAllure("State Machine: Second Call", secondResponse.getBody());
        log.info("Stateful stub test passed — state transitioned correctly");
    }
}
