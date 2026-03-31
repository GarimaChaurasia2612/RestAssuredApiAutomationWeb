package com.framework.base;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.testng.IRetryAnalyzer;
import org.testng.ITestResult;

/**
 * TestNG retry analyzer that re-runs failed tests up to {@value #MAX_RETRY_COUNT} times.
 *
 * <p>Wire this into a suite XML:
 * <pre>
 *   &lt;listener class-name="com.framework.base.RetryAnalyzerListener"/&gt;
 * </pre>
 * Or apply per-test via {@code @Test(retryAnalyzer = RetryAnalyzer.class)}.
 *
 * <p>Retried tests are marked as "flaky" in Allure reports thanks to the
 * {@link io.qameta.allure.testng.AllureTestNg} listener already configured in testng XML files.
 */
public class RetryAnalyzer implements IRetryAnalyzer {

    private static final Logger log = LoggerFactory.getLogger(RetryAnalyzer.class);

    /** Maximum number of retry attempts per failing test. */
    static final int MAX_RETRY_COUNT = 2;

    private int retryCount = 0;

    @Override
    public boolean retry(ITestResult result) {
        if (retryCount < MAX_RETRY_COUNT) {
            retryCount++;
            log.warn("Retrying test '{}' – attempt {}/{} after failure: {}",
                    result.getName(), retryCount, MAX_RETRY_COUNT,
                    result.getThrowable() != null ? result.getThrowable().getMessage() : "unknown");
            return true;
        }
        log.error("Test '{}' failed after {} attempts", result.getName(), MAX_RETRY_COUNT + 1);
        return false;
    }
}
