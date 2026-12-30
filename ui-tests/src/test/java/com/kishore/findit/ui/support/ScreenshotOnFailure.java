package com.kishore.findit.ui.support;

import org.junit.jupiter.api.extension.AfterTestExecutionCallback;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.openqa.selenium.OutputType;
import org.openqa.selenium.TakesScreenshot;
import org.openqa.selenium.WebDriver;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.function.Supplier;

/**
 * When a test fails, saves a picture of the browser to target/screenshots.
 * The picture shows what the page looked like at the moment of the failure,
 * which is usually the fastest way to understand what went wrong.
 */
public class ScreenshotOnFailure implements AfterTestExecutionCallback {

    private final Supplier<WebDriver> driver;

    public ScreenshotOnFailure(Supplier<WebDriver> driver) {
        this.driver = driver;
    }

    @Override
    public void afterTestExecution(ExtensionContext context) {
        if (context.getExecutionException().isEmpty() || driver.get() == null) {
            return;
        }
        try {
            Path folder = Paths.get("target", "screenshots");
            Files.createDirectories(folder);
            String name = context.getRequiredTestClass().getSimpleName() + "-"
                    + context.getRequiredTestMethod().getName() + ".png";
            byte[] image = ((TakesScreenshot) driver.get()).getScreenshotAs(OutputType.BYTES);
            Files.write(folder.resolve(name), image);
            System.out.println("Screenshot saved: " + folder.resolve(name).toAbsolutePath());
        } catch (Exception exception) {
            System.out.println("Could not save a screenshot: " + exception.getMessage());
        }
    }
}
