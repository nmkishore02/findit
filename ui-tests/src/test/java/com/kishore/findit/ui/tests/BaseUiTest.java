package com.kishore.findit.ui.tests;

import com.kishore.findit.ui.pages.LoginPage;
import com.kishore.findit.ui.support.DriverFactory;
import com.kishore.findit.ui.support.ScreenshotOnFailure;
import com.kishore.findit.ui.support.TestConfig;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.openqa.selenium.WebDriver;

/**
 * Every UI test class extends this. Each test gets a brand-new browser
 * (so no cookies or login are left over from another test) and the browser
 * is closed afterwards, whether the test passed or failed.
 */
abstract class BaseUiTest {

    protected WebDriver driver;

    @RegisterExtension
    final ScreenshotOnFailure screenshotOnFailure = new ScreenshotOnFailure(() -> driver);

    @BeforeEach
    void startBrowser() {
        driver = DriverFactory.create();
    }

    @AfterEach
    void closeBrowser() {
        if (driver != null) {
            driver.quit();
        }
    }

    /** Logs in through the login page and waits for the dashboard. */
    protected void loginThroughUi(String email) {
        LoginPage loginPage = new LoginPage(driver).open();
        loginPage.login(email, TestConfig.PASSWORD);
        loginPage.waitForUrlContaining("/dashboard");
    }
}
