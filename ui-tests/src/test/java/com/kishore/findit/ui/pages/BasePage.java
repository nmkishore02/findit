package com.kishore.findit.ui.pages;

import com.kishore.findit.ui.support.TestConfig;

import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.Keys;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.time.Duration;
import java.util.List;

/**
 * Shared code for all page objects.
 *
 * Page Object Model: each screen of the application gets one class that
 * knows how to find and use the elements on that screen. Tests call methods
 * such as loginPage.login(email, password) and never touch locators. If the
 * screen changes, only its page class changes - not every test.
 *
 * Locators use the data-testid attributes that were added to the React
 * components for testing, so they keep working when the styling or the
 * wording changes.
 *
 * Waiting: the tests never use Thread.sleep. They use explicit waits, which
 * continue as soon as the condition is true and fail after 10 seconds.
 */
public abstract class BasePage {

    protected final WebDriver driver;
    protected final WebDriverWait wait;

    protected BasePage(WebDriver driver) {
        this.driver = driver;
        this.wait = new WebDriverWait(driver, Duration.ofSeconds(10));
    }

    protected static By testId(String id) {
        return By.cssSelector("[data-testid='" + id + "']");
    }

    protected void openPath(String path) {
        driver.get(TestConfig.BASE_URL + path);
    }

    protected WebElement visible(By locator) {
        return wait.until(ExpectedConditions.visibilityOfElementLocated(locator));
    }

    protected void click(By locator) {
        click(wait.until(ExpectedConditions.elementToBeClickable(locator)));
    }

    /**
     * Brings the element to the middle of the window, then clicks it.
     * The site uses smooth (animated) scrolling; without this step Selenium
     * can click while the page is still moving and miss the element.
     */
    protected void click(WebElement element) {
        ((JavascriptExecutor) driver).executeScript(
                "arguments[0].scrollIntoView({block: 'center', behavior: 'instant'});", element);
        element.click();
    }

    protected void type(By locator, String text) {
        WebElement field = visible(locator);
        // Select whatever is already in the field and replace it. (clear() alone
        // does not tell React that the value changed.)
        field.sendKeys(Keys.chord(Keys.CONTROL, "a"), Keys.DELETE);
        field.sendKeys(text);
    }

    protected String textOf(By locator) {
        return visible(locator).getText().trim();
    }

    protected boolean isPresent(By locator) {
        return !driver.findElements(locator).isEmpty();
    }

    protected List<String> textsOf(By locator) {
        return driver.findElements(locator).stream().map(element -> element.getText().trim()).toList();
    }

    public void waitForUrlContaining(String part) {
        wait.until(ExpectedConditions.urlContains(part));
    }

    public String currentPath() {
        return driver.getCurrentUrl().replace(TestConfig.BASE_URL, "");
    }

    /** The green success message shown after an action. */
    public String successMessage() {
        return textOf(By.cssSelector("[data-testid='flash-success'] .flash-text"));
    }

    // ------------------------------------------------------ navigation bar

    public boolean isLoggedIn() {
        wait.until(driver -> isPresent(testId("nav-logout")) || isPresent(testId("nav-login")));
        return isPresent(testId("nav-logout"));
    }

    public String navGreeting() {
        return textOf(testId("nav-user"));
    }

    public void logout() {
        click(testId("nav-logout"));
        visible(testId("nav-login"));
        wait.until(driver -> currentPath().equals("/"));
    }
}
