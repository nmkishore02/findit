package com.kishore.findit.ui.pages;

import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;

public class ItemDetailPage extends BasePage {

    public ItemDetailPage(WebDriver driver) {
        super(driver);
    }

    public ItemDetailPage open(long itemId) {
        openPath("/items/" + itemId);
        return waitUntilShown();
    }

    public ItemDetailPage waitUntilShown() {
        visible(testId("item-detail"));
        return this;
    }

    public long itemId() {
        String path = currentPath();
        return Long.parseLong(path.substring(path.lastIndexOf('/') + 1));
    }

    public String title() {
        return textOf(testId("detail-title"));
    }

    public String type() {
        return textOf(testId("detail-type"));
    }

    public String status() {
        return textOf(testId("detail-status"));
    }

    public String category() {
        return textOf(testId("detail-category"));
    }

    public String location() {
        return textOf(testId("detail-location"));
    }

    public String reporter() {
        return textOf(testId("detail-reporter"));
    }

    public boolean hasOwnerButtons() {
        return isPresent(testId("detail-edit")) && isPresent(testId("detail-delete"));
    }

    public boolean hasLoginToContactButton() {
        return isPresent(testId("detail-login"));
    }

    public boolean showsContactEmail() {
        return isPresent(testId("detail-contact-email"));
    }

    public String contactEmail() {
        return textOf(testId("detail-contact-email"));
    }

    /** True when the photo is on the page AND the browser really loaded it from the server. */
    public boolean photoIsLoaded() {
        WebElement photo = visible(testId("detail-photo"));
        return wait.until(driver -> (Boolean) ((JavascriptExecutor) driver).executeScript(
                "return arguments[0].complete && arguments[0].naturalWidth > 0;", photo));
    }

    public boolean hasPhoto() {
        return isPresent(testId("detail-photo"));
    }

    public void clickEdit() {
        click(testId("detail-edit"));
    }
}
