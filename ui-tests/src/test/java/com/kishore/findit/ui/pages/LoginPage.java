package com.kishore.findit.ui.pages;

import org.openqa.selenium.WebDriver;
import org.openqa.selenium.support.ui.ExpectedConditions;

public class LoginPage extends BasePage {

    public LoginPage(WebDriver driver) {
        super(driver);
    }

    public LoginPage open() {
        openPath("/login");
        visible(testId("login-form"));
        return this;
    }

    public void waitUntilShown() {
        visible(testId("login-form"));
    }

    public void login(String email, String password) {
        type(testId("login-email"), email);
        type(testId("login-password"), password);
        click(testId("login-submit"));
    }

    public String formError() {
        return textOf(testId("login-error"));
    }

    /** Waits until the error message contains the given words, then returns it. */
    public String formErrorContaining(String words) {
        wait.until(ExpectedConditions.textToBePresentInElementLocated(testId("login-error"), words));
        return formError();
    }

    public boolean showsLoginRequiredNotice() {
        return isPresent(testId("login-required"));
    }
}
