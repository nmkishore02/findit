package com.kishore.findit.ui.support;

import org.openqa.selenium.WebDriver;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.edge.EdgeDriver;
import org.openqa.selenium.edge.EdgeOptions;

/**
 * Creates the browser. Selenium Manager (built into Selenium 4) downloads
 * the matching chromedriver / msedgedriver automatically, so nothing has to
 * be installed by hand.
 */
public final class DriverFactory {

    private DriverFactory() {
    }

    public static WebDriver create() {
        return switch (TestConfig.BROWSER) {
            case "edge" -> {
                EdgeOptions options = new EdgeOptions();
                if (TestConfig.HEADLESS) {
                    options.addArguments("--headless=new");
                }
                options.addArguments("--window-size=1366,900");
                yield new EdgeDriver(options);
            }
            case "chrome" -> {
                ChromeOptions options = new ChromeOptions();
                if (TestConfig.HEADLESS) {
                    options.addArguments("--headless=new");
                }
                // --no-sandbox is needed on some CI machines (for example GitHub Actions).
                options.addArguments("--window-size=1366,900", "--no-sandbox", "--disable-dev-shm-usage");
                yield new ChromeDriver(options);
            }
            default -> throw new IllegalArgumentException(
                    "Unknown browser '" + TestConfig.BROWSER + "'. Use chrome or edge.");
        };
    }
}
