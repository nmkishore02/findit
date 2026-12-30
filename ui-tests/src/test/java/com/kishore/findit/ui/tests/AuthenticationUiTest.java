package com.kishore.findit.ui.tests;

import com.kishore.findit.ui.pages.DashboardPage;
import com.kishore.findit.ui.pages.ItemFormPage;
import com.kishore.findit.ui.pages.LoginPage;
import com.kishore.findit.ui.pages.RegisterPage;
import com.kishore.findit.ui.support.ApiHelper;
import com.kishore.findit.ui.support.TestConfig;
import com.kishore.findit.ui.support.TestData;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("Registration, login and logout")
class AuthenticationUiTest extends BaseUiTest {

    @Test
    @DisplayName("TC-AUTO-01 A new user can register and lands on the dashboard")
    void registerNewUser() {
        String email = TestData.uniqueEmail();
        RegisterPage registerPage = new RegisterPage(driver).open();

        registerPage.register("Asha Rao", email, TestConfig.PASSWORD, TestConfig.PASSWORD);

        DashboardPage dashboard = new DashboardPage(driver).waitUntilShown();
        assertThat(dashboard.currentPath()).isEqualTo("/dashboard");
        assertThat(dashboard.successMessage()).isEqualTo("Account created. Welcome, Asha!");
        assertThat(dashboard.greetingName()).isEqualTo("Asha.");
        assertThat(dashboard.profileEmail()).isEqualTo(email);
        assertThat(dashboard.navGreeting()).isEqualTo("Hi, Asha");
        assertThat(dashboard.showsEmptyState()).isTrue();
    }

    @Test
    @DisplayName("TC-AUTO-02 The registration form shows a message under every invalid field")
    void registrationValidation() {
        RegisterPage registerPage = new RegisterPage(driver).open();

        registerPage.submit();
        assertThat(registerPage.fieldError("name")).isEqualTo("Name is required");
        assertThat(registerPage.fieldError("email")).isEqualTo("Email is required");
        assertThat(registerPage.fieldError("password")).isEqualTo("Password is required");

        registerPage.register("Asha Rao", "not-an-email", "short", "different");
        assertThat(registerPage.fieldError("email")).isEqualTo("Enter a valid email address");
        assertThat(registerPage.fieldError("password")).isEqualTo("Password must be 8 to 72 characters");
        assertThat(registerPage.fieldError("confirmPassword")).isEqualTo("Passwords do not match");
        assertThat(registerPage.currentPath()).isEqualTo("/register");
    }

    @Test
    @DisplayName("TC-AUTO-03 Registering with an email that already exists shows an error")
    void duplicateEmail() {
        String email = TestData.uniqueEmail();
        ApiHelper.registeredUser("First User", email);

        RegisterPage registerPage = new RegisterPage(driver).open();
        registerPage.register("Second User", email.toUpperCase(), TestConfig.PASSWORD, TestConfig.PASSWORD);

        assertThat(registerPage.formError()).isEqualTo("Email is already registered");
        assertThat(registerPage.currentPath()).isEqualTo("/register");
    }

    @Test
    @DisplayName("TC-AUTO-04 Login with a wrong password shows an error and stays on the login page")
    void loginWithWrongPassword() {
        String email = TestData.uniqueEmail();
        ApiHelper.registeredUser("Asha Rao", email);

        LoginPage loginPage = new LoginPage(driver).open();
        loginPage.login(email, "WrongPassword1");

        assertThat(loginPage.formError()).isEqualTo("Invalid email or password");
        assertThat(loginPage.currentPath()).isEqualTo("/login");
        assertThat(loginPage.isLoggedIn()).isFalse();
    }

    @Test
    @DisplayName("TC-AUTO-05 A user can log in, stays logged in after a reload, and can log out")
    void loginReloadAndLogout() {
        String email = TestData.uniqueEmail();
        ApiHelper.registeredUser("Ravi Kumar", email);

        LoginPage loginPage = new LoginPage(driver).open();
        loginPage.login(email, TestConfig.PASSWORD);

        DashboardPage dashboard = new DashboardPage(driver).waitUntilShown();
        assertThat(dashboard.successMessage()).isEqualTo("Welcome back, Ravi!");

        driver.navigate().refresh();
        dashboard.waitUntilShown();
        assertThat(dashboard.isLoggedIn()).isTrue();

        dashboard.logout();
        assertThat(dashboard.currentPath()).isEqualTo("/");
        assertThat(dashboard.isLoggedIn()).isFalse();
    }

    @Test
    @DisplayName("TC-AUTO-06 A protected page sends a visitor to login and brings them back afterwards")
    void protectedPageRedirectsToLogin() {
        String email = TestData.uniqueEmail();
        ApiHelper.registeredUser("Asha Rao", email);

        driver.get(TestConfig.BASE_URL + "/report");

        LoginPage loginPage = new LoginPage(driver);
        loginPage.waitUntilShown();
        assertThat(loginPage.currentPath()).isEqualTo("/login");
        assertThat(loginPage.showsLoginRequiredNotice()).isTrue();

        loginPage.login(email, TestConfig.PASSWORD);

        new ItemFormPage(driver).waitUntilShown();
        assertThat(loginPage.currentPath()).isEqualTo("/report");
    }

    @Test
    @DisplayName("TC-AUTO-07 After 5 wrong passwords the account is locked, even for the correct password")
    void accountLocksAfterFiveWrongPasswords() {
        String email = TestData.uniqueEmail();
        ApiHelper.registeredUser("Asha Rao", email);
        LoginPage loginPage = new LoginPage(driver).open();

        for (int attempt = 1; attempt <= 5; attempt++) {
            loginPage.login(email, "WrongPassword" + attempt);
            loginPage.formErrorContaining("Invalid email or password");
        }

        loginPage.login(email, TestConfig.PASSWORD);

        assertThat(loginPage.formErrorContaining("Too many failed login attempts"))
                .isEqualTo("Too many failed login attempts. Try again in 15 minutes.");
        assertThat(loginPage.isLoggedIn()).isFalse();
    }
}
