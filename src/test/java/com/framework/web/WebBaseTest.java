package com.framework.web;

import com.framework.base.RetryAnalyzerListener;
import com.framework.config.ConfigManager;
import com.framework.listener.TestManagementListener;
import io.qameta.allure.Allure;
import io.qameta.allure.testng.AllureTestNg;
import org.openqa.selenium.WebDriver;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.testng.ITestResult;
import org.testng.annotations.*;

import java.lang.reflect.Method;

/**
 * Base class for all web (browser) UI test classes.
 *
 * <p>Manages the WebDriver lifecycle, attaches screenshots on test failure, and
 * provides convenient access to the active {@link WebDriver} instance.
 *
 * <p>All web test classes should extend this class:
 * <pre>
 *   &#64;Epic("Web UI")
 *   public class LoginTest extends WebBaseTest {
 *       &#64;Test
 *       public void testLogin_validCredentials_redirectsToDashboard() {
 *           driver.get(config.getBaseUrl() + "/login");
 *           ...
 *       }
 *   }
 * </pre>
 *
 * <p>Run web tests with:
 * <pre>
 *   mvn test -P web -Dbrowser=chrome -Dheadless=true -Denv=staging
 * </pre>
 */
@Listeners({AllureTestNg.class, RetryAnalyzerListener.class, TestManagementListener.class})
public abstract class WebBaseTest {

    protected final Logger log = LoggerFactory.getLogger(getClass());
    protected ConfigManager config;
    protected WebDriver driver;

    @BeforeSuite(alwaysRun = true)
    public void globalSetup() {
        config = ConfigManager.getInstance();
        log.info("=== Web Test Suite Starting | Environment: {} | Base URL: {} ===",
                config.getEnvironment(), config.getBaseUrl());
    }

    @BeforeMethod(alwaysRun = true)
    public void setUpDriver(Method method) {
        log.info(">>> Starting web test: {}", method.getName());
        driver = WebDriverFactory.getDriver();
        Allure.step("Browser started: " + System.getProperty("browser", "chrome"));
    }

    @AfterMethod(alwaysRun = true)
    public void tearDownDriver(ITestResult result, Method method) {
        if (result.getStatus() == ITestResult.FAILURE) {
            log.warn("Test '{}' FAILED – capturing screenshot", method.getName());
            captureScreenshotOnFailure(method.getName());
        }
        WebDriverFactory.quitDriver();
        log.info("<<< Finished web test: {} [{}]", method.getName(), statusLabel(result.getStatus()));
    }

    @AfterSuite(alwaysRun = true)
    public void globalTearDown() {
        log.info("=== Web Test Suite Completed ===");
        ConfigManager.reset();
    }

    // ==================== Helpers ====================

    private void captureScreenshotOnFailure(String testName) {
        try {
            org.openqa.selenium.TakesScreenshot ts = (org.openqa.selenium.TakesScreenshot) driver;
            byte[] screenshot = ts.getScreenshotAs(org.openqa.selenium.OutputType.BYTES);
            Allure.addAttachment("Failure Screenshot – " + testName,
                    "image/png", new java.io.ByteArrayInputStream(screenshot), ".png");
        } catch (Exception e) {
            log.warn("Could not capture failure screenshot: {}", e.getMessage());
        }
    }

    private String statusLabel(int status) {
        return switch (status) {
            case ITestResult.SUCCESS -> "PASSED";
            case ITestResult.FAILURE -> "FAILED";
            case ITestResult.SKIP    -> "SKIPPED";
            default                  -> "UNKNOWN";
        };
    }
}
