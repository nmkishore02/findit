package com.kishore.findit.ui.pages;

import org.openqa.selenium.WebDriver;
import org.openqa.selenium.support.ui.Select;

import java.nio.file.Path;

/** The form used on both "Report an item" and "Edit report". */
public class ItemFormPage extends BasePage {

    public ItemFormPage(WebDriver driver) {
        super(driver);
    }

    public ItemFormPage openNewReport() {
        openPath("/report");
        return waitUntilShown();
    }

    public ItemFormPage openEdit(long itemId) {
        openPath("/items/" + itemId + "/edit");
        return waitUntilShown();
    }

    public ItemFormPage waitUntilShown() {
        visible(testId("item-form"));
        return this;
    }

    public ItemFormPage chooseFound() {
        // The radio button itself is visually hidden; its label is what the user clicks.
        click(driver.findElement(testId("input-type-found")).findElement(org.openqa.selenium.By.xpath("..")));
        return this;
    }

    public ItemFormPage setTitle(String title) {
        type(testId("input-title"), title);
        return this;
    }

    public ItemFormPage setDescription(String description) {
        type(testId("input-description"), description);
        return this;
    }

    public ItemFormPage setCategory(String category) {
        new Select(visible(testId("input-category"))).selectByVisibleText(category);
        return this;
    }

    public ItemFormPage setLocation(String location) {
        type(testId("input-location"), location);
        return this;
    }

    /** Only on the edit form. Visible text is "Open" or "Claimed". */
    public ItemFormPage setStatus(String status) {
        new Select(visible(testId("input-status"))).selectByVisibleText(status);
        return this;
    }

    /** A file input is filled by "typing" the file's full path into it. */
    public ItemFormPage choosePhoto(Path file) {
        driver.findElement(testId("input-photo")).sendKeys(file.toAbsolutePath().toString());
        return this;
    }

    public boolean showsPhotoPreview() {
        return isPresent(testId("photo-preview"));
    }

    public void submit() {
        click(testId("form-submit"));
    }

    public String fieldError(String field) {
        return textOf(testId("error-" + field));
    }

    public String formError() {
        return textOf(testId("form-error"));
    }

    public boolean showsNotYourReport() {
        wait.until(driver -> isPresent(testId("edit-forbidden")) || isPresent(testId("item-form")));
        return isPresent(testId("edit-forbidden"));
    }
}
