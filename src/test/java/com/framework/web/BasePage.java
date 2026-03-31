package com.framework.web;

import io.qameta.allure.Allure;
import io.qameta.allure.Step;
import org.openqa.selenium.*;
import org.openqa.selenium.support.PageFactory;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.ByteArrayInputStream;
import java.time.Duration;

/**
 * Base class for all Page Object Model (POM) page classes.
 *
 * <p>Provides common Selenium helper methods with built-in explicit waits,
 * error handling, and Allure screenshot attachment on failure.
 *
 * <p>Extend this class for every page in the web test suite:
 * <pre>
 *   public class LoginPage extends BasePage {
 *       &#64;FindBy(id = "username") private WebElement usernameInput;
 *
 *       public LoginPage(WebDriver driver) { super(driver); }
 *
 *       public void login(String user, String pass) {
 *           type(usernameInput, user);
 *           click(loginButton);
 *       }
 *   }
 * </pre>
 */
public abstract class BasePage {

    protected final Logger log = LoggerFactory.getLogger(getClass());
    protected final WebDriver driver;
    protected final WebDriverWait wait;

    private static final int DEFAULT_WAIT_SECONDS = 10;

    protected BasePage(WebDriver driver) {
        this.driver = driver;
        this.wait   = new WebDriverWait(driver, Duration.ofSeconds(DEFAULT_WAIT_SECONDS));
        PageFactory.initElements(driver, this);
    }

    // ==================== Navigation ====================

    @Step("Navigate to: {url}")
    public void navigateTo(String url) {
        log.info("Navigating to: {}", url);
        driver.get(url);
    }

    public String getCurrentUrl() {
        return driver.getCurrentUrl();
    }

    public String getPageTitle() {
        return driver.getTitle();
    }

    // ==================== Element Interactions ====================

    @Step("Click on element")
    protected void click(WebElement element) {
        wait.until(ExpectedConditions.elementToBeClickable(element));
        log.debug("Clicking element: {}", element);
        element.click();
    }

    @Step("Type '{text}' into element")
    protected void type(WebElement element, String text) {
        wait.until(ExpectedConditions.visibilityOf(element));
        element.clear();
        element.sendKeys(text);
        log.debug("Typed '{}' into element", text);
    }

    @Step("Get text from element")
    protected String getText(WebElement element) {
        wait.until(ExpectedConditions.visibilityOf(element));
        return element.getText();
    }

    @Step("Check element is displayed")
    protected boolean isDisplayed(WebElement element) {
        try {
            return element.isDisplayed();
        } catch (NoSuchElementException | StaleElementReferenceException e) {
            return false;
        }
    }

    // ==================== Wait Helpers ====================

    protected WebElement waitForVisibility(By locator) {
        return wait.until(ExpectedConditions.visibilityOfElementLocated(locator));
    }

    protected WebElement waitForClickable(By locator) {
        return wait.until(ExpectedConditions.elementToBeClickable(locator));
    }

    protected void waitForUrlContains(String urlFragment) {
        wait.until(ExpectedConditions.urlContains(urlFragment));
    }

    // ==================== Screenshots ====================

    /**
     * Takes a screenshot and attaches it to the current Allure report step.
     *
     * @param name descriptive name shown in the Allure report
     */
    public void takeScreenshot(String name) {
        try {
            byte[] screenshot = ((TakesScreenshot) driver).getScreenshotAs(OutputType.BYTES);
            Allure.addAttachment(name, "image/png", new ByteArrayInputStream(screenshot), ".png");
            log.debug("Screenshot '{}' attached to Allure report", name);
        } catch (Exception e) {
            log.warn("Failed to take screenshot '{}': {}", name, e.getMessage());
        }
    }

    // ==================== JavaScript ====================

    protected Object executeScript(String script, Object... args) {
        return ((JavascriptExecutor) driver).executeScript(script, args);
    }

    protected void scrollToElement(WebElement element) {
        executeScript("arguments[0].scrollIntoView(true);", element);
    }
}
