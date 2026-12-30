package com.kishore.findit.ui.pages;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;

import java.util.List;

public class DashboardPage extends BasePage {

    public DashboardPage(WebDriver driver) {
        super(driver);
    }

    public DashboardPage open() {
        openPath("/dashboard");
        return waitUntilShown();
    }

    /** Waits until the dashboard and its list of reports have finished loading. */
    public DashboardPage waitUntilShown() {
        visible(testId("dashboard"));
        wait.until(driver -> isPresent(testId("my-reports")) || isPresent(testId("dashboard-empty")));
        return this;
    }

    public String greetingName() {
        return textOf(testId("dashboard-name"));
    }

    public String profileEmail() {
        return textOf(testId("profile-email"));
    }

    public int totalReports() {
        return Integer.parseInt(textOf(testId("my-total")));
    }

    public int claimedReports() {
        return Integer.parseInt(textOf(testId("my-claimed")));
    }

    public List<String> reportTitles() {
        return textsOf(testId("my-report-title"));
    }

    public boolean showsEmptyState() {
        return isPresent(testId("dashboard-empty"));
    }

    private WebElement rowFor(String title) {
        By row = By.xpath("//li[@data-testid='my-report'][.//a[@data-testid='my-report-title' and normalize-space()='"
                + title + "']]");
        return visible(row);
    }

    public void markClaimed(String title) {
        int before = claimedReports();
        click(rowFor(title).findElement(testId("my-report-toggle")));
        wait.until(ExpectedConditions.textToBe(testId("my-claimed"), String.valueOf(before + 1)));
    }

    public void clickDelete(String title) {
        click(rowFor(title).findElement(testId("my-report-delete")));
        visible(testId("confirm-dialog"));
    }

    public String confirmDialogText() {
        return textOf(testId("confirm-dialog"));
    }

    public void cancelDelete() {
        click(testId("confirm-cancel"));
        wait.until(ExpectedConditions.invisibilityOfElementLocated(testId("confirm-dialog")));
    }

    public void confirmDelete() {
        click(testId("confirm-ok"));
        wait.until(ExpectedConditions.invisibilityOfElementLocated(testId("confirm-dialog")));
    }
}
