package com.framework.util;

import com.framework.client.ApiResponse;
import io.restassured.response.Response;
import org.assertj.core.api.SoftAssertions;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.function.Consumer;

/**
 * Custom assertion utilities that wrap AssertJ and provide domain-specific
 * assertion methods for API responses.
 *
 * <p>Supports both hard assertions (fail-fast) and soft assertions (collect-all).
 *
 * <p>Example — hard assertions:
 * <pre>
 *   AssertionUtil.assertStatusCode(response, 200);
 *   AssertionUtil.assertBodyContains(response, "Alice");
 * </pre>
 *
 * <p>Example — soft assertions:
 * <pre>
 *   AssertionUtil.softAssert(softly -> {
 *       softly.assertThat(response.statusCode()).isEqualTo(200);
 *       softly.assertThat(response.body().asString()).contains("Alice");
 *   });
 * </pre>
 */
public final class AssertionUtil {

    private static final Logger log = LoggerFactory.getLogger(AssertionUtil.class);

    private AssertionUtil() {}

    // ==================== Status Code Assertions ====================

    public static void assertStatusCode(ApiResponse response, int expectedStatus) {
        log.debug("Asserting status code: expected={} actual={}", expectedStatus, response.getStatusCode());
        if (response.getStatusCode() != expectedStatus) {
            throw new AssertionError(String.format(
                    "Expected status code %d but got %d. Body: %s",
                    expectedStatus, response.getStatusCode(), response.getBody()));
        }
    }

    public static void assertStatusCode(Response response, int expectedStatus) {
        log.debug("Asserting status code: expected={} actual={}", expectedStatus, response.statusCode());
        response.then().statusCode(expectedStatus);
    }

    public static void assertSuccess(ApiResponse response) {
        if (!response.isSuccess()) {
            throw new AssertionError(String.format(
                    "Expected successful response (2xx) but got %d. Body: %s",
                    response.getStatusCode(), response.getBody()));
        }
    }

    // ==================== Body Assertions ====================

    public static void assertBodyContains(ApiResponse response, String expectedText) {
        if (!response.getBody().contains(expectedText)) {
            throw new AssertionError(String.format(
                    "Response body does not contain '%s'. Actual body: %s",
                    expectedText, response.getBody()));
        }
    }

    public static void assertBodyContains(Response response, String expectedText) {
        response.then().body(org.hamcrest.Matchers.containsString(expectedText));
    }

    public static void assertBodyNotEmpty(ApiResponse response) {
        if (response.getBody() == null || response.getBody().isBlank()) {
            throw new AssertionError("Response body is empty or null");
        }
    }

    // ==================== Response Time Assertions ====================

    public static void assertResponseTimeBelow(ApiResponse response, long maxMs) {
        if (response.getResponseTimeMs() > maxMs) {
            throw new AssertionError(String.format(
                    "Response time %dms exceeded maximum of %dms",
                    response.getResponseTimeMs(), maxMs));
        }
    }

    // ==================== Header Assertions ====================

    public static void assertHeaderPresent(ApiResponse response, String headerName) {
        if (!response.getHeaders().containsKey(headerName)) {
            throw new AssertionError("Expected header '" + headerName + "' not present in response");
        }
    }

    public static void assertHeaderValue(ApiResponse response, String headerName, String expectedValue) {
        String actual = response.getHeaders().get(headerName);
        if (!expectedValue.equals(actual)) {
            throw new AssertionError(String.format(
                    "Header '%s': expected '%s' but got '%s'", headerName, expectedValue, actual));
        }
    }

    // ==================== Soft Assertions ====================

    /**
     * Executes all assertions within the consumer as soft assertions (collect-all failures).
     */
    public static void softAssert(Consumer<SoftAssertions> assertions) {
        SoftAssertions softly = new SoftAssertions();
        assertions.accept(softly);
        softly.assertAll();
    }

    // ==================== Response Comparison ====================

    /**
     * Compares two API responses for regression testing.
     * Only status code and body are compared (headers and timing are excluded).
     */
    public static void assertResponsesEqual(ApiResponse baseline, ApiResponse current) {
        softAssert(softly -> {
            softly.assertThat(current.getStatusCode())
                    .as("Status code regression")
                    .isEqualTo(baseline.getStatusCode());
            softly.assertThat(current.getBody())
                    .as("Response body regression")
                    .isEqualTo(baseline.getBody());
        });
    }
}
