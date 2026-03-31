package com.framework.web;

import io.github.bonigarcia.wdm.WebDriverManager;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.edge.EdgeDriver;
import org.openqa.selenium.edge.EdgeOptions;
import org.openqa.selenium.firefox.FirefoxDriver;
import org.openqa.selenium.firefox.FirefoxOptions;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Duration;

/**
 * Thread-safe factory that creates and manages {@link WebDriver} instances.
 *
 * <p>Supported browsers (controlled by the {@code browser} system property):
 * <ul>
 *   <li>{@code chrome}  (default) – headless when {@code headless=true}</li>
 *   <li>{@code firefox}           – headless when {@code headless=true}</li>
 *   <li>{@code edge}</li>
 * </ul>
 *
 * <p>WebDriverManager automatically downloads the correct driver binary.
 *
 * <p>Usage:
 * <pre>
 *   WebDriver driver = WebDriverFactory.getDriver();
 *   driver.get("https://example.com");
 *   WebDriverFactory.quitDriver();
 * </pre>
 *
 * <p>Run with a specific browser:
 * <pre>
 *   mvn test -P web -Dbrowser=firefox -Dheadless=true
 * </pre>
 */
public final class WebDriverFactory {

    private static final Logger log = LoggerFactory.getLogger(WebDriverFactory.class);

    private static final ThreadLocal<WebDriver> DRIVER_THREAD_LOCAL = new ThreadLocal<>();

    /** Default implicit wait applied to every driver instance. */
    private static final int IMPLICIT_WAIT_SECONDS = 10;
    /** Default page-load timeout. */
    private static final int PAGE_LOAD_TIMEOUT_SECONDS = 30;

    private WebDriverFactory() {}

    /**
     * Returns (or lazily creates) the {@link WebDriver} for the current thread.
     */
    public static WebDriver getDriver() {
        if (DRIVER_THREAD_LOCAL.get() == null) {
            DRIVER_THREAD_LOCAL.set(createDriver());
        }
        return DRIVER_THREAD_LOCAL.get();
    }

    /**
     * Quits the driver for the current thread and removes it from the thread-local store.
     */
    public static void quitDriver() {
        WebDriver driver = DRIVER_THREAD_LOCAL.get();
        if (driver != null) {
            try {
                driver.quit();
                log.info("WebDriver quit successfully");
            } catch (Exception e) {
                log.warn("Error while quitting WebDriver: {}", e.getMessage());
            } finally {
                DRIVER_THREAD_LOCAL.remove();
            }
        }
    }

    // ==================== Private Helpers ====================

    private static WebDriver createDriver() {
        String browser  = System.getProperty("browser",  "chrome").toLowerCase();
        boolean headless = Boolean.parseBoolean(System.getProperty("headless", "true"));
        log.info("Creating WebDriver: browser={}, headless={}", browser, headless);

        WebDriver driver = switch (browser) {
            case "firefox" -> createFirefoxDriver(headless);
            case "edge"    -> createEdgeDriver();
            default        -> createChromeDriver(headless);
        };

        driver.manage().timeouts().implicitlyWait(Duration.ofSeconds(IMPLICIT_WAIT_SECONDS));
        driver.manage().timeouts().pageLoadTimeout(Duration.ofSeconds(PAGE_LOAD_TIMEOUT_SECONDS));
        driver.manage().window().maximize();
        return driver;
    }

    private static WebDriver createChromeDriver(boolean headless) {
        WebDriverManager.chromedriver().setup();
        ChromeOptions options = new ChromeOptions();
        if (headless) {
            options.addArguments("--headless=new");
        }
        options.addArguments("--no-sandbox", "--disable-dev-shm-usage", "--disable-gpu",
                             "--window-size=1920,1080", "--remote-allow-origins=*");
        return new ChromeDriver(options);
    }

    private static WebDriver createFirefoxDriver(boolean headless) {
        WebDriverManager.firefoxdriver().setup();
        FirefoxOptions options = new FirefoxOptions();
        if (headless) {
            options.addArguments("-headless");
        }
        return new FirefoxDriver(options);
    }

    private static WebDriver createEdgeDriver() {
        WebDriverManager.edgedriver().setup();
        EdgeOptions options = new EdgeOptions();
        options.addArguments("--headless=new", "--no-sandbox", "--disable-dev-shm-usage");
        return new EdgeDriver(options);
    }
}
