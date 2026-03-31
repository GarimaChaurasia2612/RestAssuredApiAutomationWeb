package com.framework.listener;

import io.qameta.allure.TmsLink;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.testng.ITestListener;
import org.testng.ITestResult;

import java.lang.reflect.Method;

/**
 * TestNG listener that integrates test execution results with an external test management
 * system (e.g. TestRail, Jira Xray).
 *
 * <p>The listener reads the {@link TmsLink} annotation on each test method to obtain the
 * test-case ID and, when configured, pushes the pass/fail status to the configured system
 * via environment variables.
 *
 * <p>Required environment variables (all optional – listener is a no-op when absent):
 * <ul>
 *   <li>{@code TESTRAIL_URL}        – e.g. {@code https://yourcompany.testrail.io}</li>
 *   <li>{@code TESTRAIL_USER}       – TestRail user email</li>
 *   <li>{@code TESTRAIL_API_KEY}    – TestRail API key</li>
 *   <li>{@code TESTRAIL_PROJECT_ID} – Numeric project ID</li>
 * </ul>
 *
 * <p>Usage – annotate test methods with the Allure {@code @TmsLink}:
 * <pre>
 *   &#64;Test
 *   &#64;TmsLink("TC-42")
 *   public void testGetAllUsers_returns200() { ... }
 * </pre>
 */
public class TestManagementListener implements ITestListener {

    private static final Logger log = LoggerFactory.getLogger(TestManagementListener.class);

    private final boolean enabled;
    private final String  tmsUrl;
    private final String  tmsUser;
    private final String  tmsApiKey;
    private final String  projectId;

    public TestManagementListener() {
        tmsUrl    = System.getenv("TESTRAIL_URL");
        tmsUser   = System.getenv("TESTRAIL_USER");
        tmsApiKey = System.getenv("TESTRAIL_API_KEY");
        projectId = System.getenv("TESTRAIL_PROJECT_ID");
        enabled   = tmsUrl != null && !tmsUrl.isBlank()
                 && tmsApiKey != null && !tmsApiKey.isBlank();

        if (enabled) {
            log.info("TestManagementListener enabled – pushing results to: {}", tmsUrl);
        } else {
            log.debug("TestManagementListener disabled (TESTRAIL_URL / TESTRAIL_API_KEY not set)");
        }
    }

    @Override
    public void onTestSuccess(ITestResult result) {
        reportResult(result, "passed");
    }

    @Override
    public void onTestFailure(ITestResult result) {
        reportResult(result, "failed");
    }

    @Override
    public void onTestSkipped(ITestResult result) {
        reportResult(result, "skipped");
    }

    // ==================== Private Helpers ====================

    private void reportResult(ITestResult result, String status) {
        if (!enabled) return;
        String tmsId = extractTmsId(result);
        if (tmsId == null) return;

        log.info("Reporting test result to TMS – case={}, status={}, method={}",
                tmsId, status, result.getName());

        /*
         * Extension point: replace the log statement below with a real HTTP call to
         * the TestRail (or Jira Xray) REST API.
         *
         * TestRail example:
         *   POST /index.php?/api/v2/add_result_for_case/{runId}/{caseId}
         *   Body: { "status_id": 1 }  // 1=passed, 5=failed
         *
         * The HTTP client (RestAssured / OkHttp / HttpURLConnection) should use:
         *   Authorization: Basic base64(tmsUser + ":" + tmsApiKey)
         */
        log.debug("[TMS STUB] Would POST result: projectId={}, caseId={}, status={}", projectId, tmsId, status);
    }

    /**
     * Extracts the {@link TmsLink} value from the test method, or {@code null} if not present.
     */
    private String extractTmsId(ITestResult result) {
        try {
            Method method = result.getTestClass().getRealClass()
                    .getMethod(result.getName(), result.getMethod().getConstructorOrMethod().getMethod().getParameterTypes());
            TmsLink link = method.getAnnotation(TmsLink.class);
            return link != null ? link.value() : null;
        } catch (NoSuchMethodException e) {
            return null;
        }
    }
}
