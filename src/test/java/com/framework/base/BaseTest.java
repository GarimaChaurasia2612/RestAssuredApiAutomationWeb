package com.framework.base;

import com.framework.auth.OAuth2Auth;
import com.framework.client.ClientFactory;
import com.framework.client.graphql.GraphQLClient;
import com.framework.client.rest.RestClient;
import com.framework.config.ConfigManager;
import com.framework.interceptor.LoggingInterceptor;
import io.qameta.allure.Allure;
import io.qameta.allure.Step;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.testng.ITestResult;
import org.testng.annotations.AfterMethod;
import org.testng.annotations.AfterSuite;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.BeforeSuite;

import java.lang.reflect.Method;

/**
 * Base class for all test classes.
 *
 * <p>Provides:
 * <ul>
 *   <li>Shared client instances (REST, GraphQL)</li>
 *   <li>Suite-level setup and teardown</li>
 *   <li>Method-level setup and teardown with Allure step logging</li>
 *   <li>Common config access</li>
 * </ul>
 *
 * <p>All test classes should extend this class:
 * <pre>
 *   public class UserApiTest extends BaseTest { ... }
 * </pre>
 */
public abstract class BaseTest {

    protected final Logger log = LoggerFactory.getLogger(getClass());
    protected ConfigManager config;
    protected RestClient restClient;
    protected GraphQLClient graphQLClient;

    @BeforeSuite(alwaysRun = true)
    public void globalSetup() {
        log.info("=== Test Suite Starting | Environment: {} ===",
                System.getProperty("env", "local"));
        config = ConfigManager.getInstance();
        log.info("Base URL: {}", config.getBaseUrl());
    }

    @BeforeMethod(alwaysRun = true)
    public void setUp(Method method) {
        log.info(">>> Starting test: {}", method.getName());
        restClient = ClientFactory.createRestClient();
        graphQLClient = ClientFactory.createGraphQLClient();
        Allure.step("Test started: " + method.getName());
    }

    @AfterMethod(alwaysRun = true)
    public void tearDown(ITestResult result, Method method) {
        String status = switch (result.getStatus()) {
            case ITestResult.SUCCESS -> "PASSED";
            case ITestResult.FAILURE -> "FAILED";
            case ITestResult.SKIP -> "SKIPPED";
            default -> "UNKNOWN";
        };
        log.info("<<< Finished test: {} [{}]", method.getName(), status);

        if (result.getStatus() == ITestResult.FAILURE && result.getThrowable() != null) {
            log.error("Test failed with exception: ", result.getThrowable());
            Allure.addAttachment("Failure Details", result.getThrowable().getMessage());
        }
    }

    @AfterSuite(alwaysRun = true)
    public void globalTearDown() {
        log.info("=== Test Suite Completed ===");
        OAuth2Auth.clearCache();
        ConfigManager.reset();
    }

    /**
     * Attaches a string to the current Allure report.
     */
    @Step("Attach: {name}")
    protected void attachToAllure(String name, String content) {
        Allure.addAttachment(name, content);
    }
}
