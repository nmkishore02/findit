package com.kishore.findit.ui.pages;

import org.openqa.selenium.WebDriver;

public class RegisterPage extends BasePage {

    public RegisterPage(WebDriver driver) {
        super(driver);
    }

    public RegisterPage open() {
        openPath("/register");
        visible(testId("register-form"));
        return this;
    }

    public void register(String name, String email, String password, String confirmPassword) {
        type(testId("register-name"), name);
        type(testId("register-email"), email);
        type(testId("register-password"), password);
        type(testId("register-confirm-password"), confirmPassword);
        submit();
    }

    public void submit() {
        click(testId("register-submit"));
    }

    /** The message under one field, e.g. fieldError("email"). */
    public String fieldError(String field) {
        return textOf(testId("error-" + field));
    }

    /** The message from the server, e.g. "Email is already registered". */
    public String formError() {
        return textOf(testId("register-error"));
    }
}
