package com.kishore.findit.ui.pages;

import org.openqa.selenium.WebDriver;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.Select;

import java.util.List;

public class HomePage extends BasePage {

    public HomePage(WebDriver driver) {
        super(driver);
    }

    public HomePage open() {
        openPath("/");
        visible(testId("search-input"));
        return this;
    }

    public HomePage search(String keyword) {
        type(testId("search-input"), keyword);
        return this;
    }

    /** Visible text: "All reports", "Lost items" or "Found items". */
    public HomePage filterByType(String visibleText) {
        new Select(visible(testId("filter-type"))).selectByVisibleText(visibleText);
        return this;
    }

    /** Visible text: "Any status", "Open" or "Claimed". */
    public HomePage filterByStatus(String visibleText) {
        new Select(visible(testId("filter-status"))).selectByVisibleText(visibleText);
        return this;
    }

    public HomePage filterByCategory(String category) {
        click(testId("category-" + category));
        return this;
    }

    public HomePage resetFilters() {
        click(testId("filter-reset"));
        return this;
    }

    /**
     * The search runs a moment after typing stops, so the test waits for the
     * counter to show the expected text, e.g. "3 items found".
     */
    public HomePage waitForResultCount(String expectedText) {
        wait.until(ExpectedConditions.textToBe(testId("result-count"), expectedText));
        return this;
    }

    public String resultCount() {
        return textOf(testId("result-count"));
    }

    public List<String> cardTitles() {
        return textsOf(testId("item-title"));
    }

    public List<String> cardTypes() {
        return textsOf(testId("item-type"));
    }

    public boolean showsEmptyState() {
        return isPresent(testId("items-empty"));
    }

    public String emptyStateText() {
        return textOf(testId("items-empty"));
    }

    public void openCard(String title) {
        click(org.openqa.selenium.By.xpath(
                "//a[@data-testid='item-card'][.//h3[normalize-space()='" + title + "']]"));
    }

    // ----------------------------------------------------------- pagination

    public boolean hasPagination() {
        return isPresent(testId("pagination"));
    }

    public String pageInfo() {
        return textOf(testId("page-info"));
    }

    public HomePage nextPage() {
        click(testId("page-next"));
        return this;
    }

    public HomePage previousPage() {
        click(testId("page-prev"));
        return this;
    }

    public HomePage waitForPageInfo(String expectedText) {
        wait.until(ExpectedConditions.textToBe(testId("page-info"), expectedText));
        return this;
    }

    public boolean nextButtonEnabled() {
        return visible(testId("page-next")).isEnabled();
    }

    public boolean previousButtonEnabled() {
        return visible(testId("page-prev")).isEnabled();
    }
}
