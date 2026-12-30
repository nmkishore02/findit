package com.kishore.findit.ui.tests;

import com.kishore.findit.ui.pages.DashboardPage;
import com.kishore.findit.ui.pages.ItemDetailPage;
import com.kishore.findit.ui.pages.ItemFormPage;
import com.kishore.findit.ui.support.ApiHelper;
import com.kishore.findit.ui.support.TestData;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.net.URISyntaxException;
import java.nio.file.Path;
import java.nio.file.Paths;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("Create, view, edit and delete reports")
class ItemUiTest extends BaseUiTest {

    private static Path samplePhoto() {
        try {
            return Paths.get(ItemUiTest.class.getResource("/sample-photo.png").toURI());
        } catch (URISyntaxException exception) {
            throw new IllegalStateException(exception);
        }
    }

    @Test
    @DisplayName("TC-AUTO-08 A logged-in user creates a FOUND report with a photo")
    void createReportWithPhoto() {
        String email = TestData.uniqueEmail();
        ApiHelper.registeredUser("Asha Rao", email);
        loginThroughUi(email);
        String title = "Silver watch " + TestData.uniqueWord();

        ItemFormPage form = new ItemFormPage(driver).openNewReport();
        form.chooseFound()
                .setTitle(title)
                .setDescription("Analog watch with a steel strap")
                .setCategory("Accessories")
                .setLocation("Gym locker room")
                .choosePhoto(samplePhoto());
        assertThat(form.showsPhotoPreview()).isTrue();
        form.submit();

        ItemDetailPage detail = new ItemDetailPage(driver).waitUntilShown();
        assertThat(detail.successMessage()).isEqualTo("Report submitted successfully!");
        assertThat(detail.title()).isEqualTo(title);
        assertThat(detail.type()).isEqualTo("FOUND ITEM");
        assertThat(detail.status()).isEqualTo("Open");
        assertThat(detail.category()).isEqualTo("Accessories");
        assertThat(detail.location()).isEqualTo("Gym locker room");
        assertThat(detail.reporter()).isEqualTo("Asha Rao");
        assertThat(detail.photoIsLoaded()).isTrue();
        assertThat(detail.hasOwnerButtons()).isTrue();
    }

    @Test
    @DisplayName("TC-AUTO-09 Submitting an empty report form shows the required-field messages")
    void reportFormValidation() {
        String email = TestData.uniqueEmail();
        ApiHelper.registeredUser("Asha Rao", email);
        loginThroughUi(email);

        ItemFormPage form = new ItemFormPage(driver).openNewReport();
        form.submit();

        assertThat(form.fieldError("title")).isEqualTo("Title is required");
        assertThat(form.fieldError("description")).isEqualTo("Description is required");
        assertThat(form.fieldError("location")).isEqualTo("Location is required");
        assertThat(form.formError()).isEqualTo("Please fix the highlighted fields.");

        form.setTitle("ab").submit();
        assertThat(form.fieldError("title")).isEqualTo("Title must be between 3 and 100 characters");
        assertThat(form.currentPath()).isEqualTo("/report");
    }

    @Test
    @DisplayName("TC-AUTO-10 The owner edits a report and marks it as claimed")
    void editReport() {
        String email = TestData.uniqueEmail();
        ApiHelper api = ApiHelper.registeredUser("Asha Rao", email);
        long itemId = api.createItem("Blue umbrela", "Folding umbrella", "Other", "Canteen", "LOST");
        loginThroughUi(email);

        ItemDetailPage detail = new ItemDetailPage(driver).open(itemId);
        detail.clickEdit();

        ItemFormPage form = new ItemFormPage(driver).waitUntilShown();
        form.setTitle("Blue umbrella")
                .setLocation("Canteen, near the door")
                .setStatus("Claimed")
                .submit();

        detail.waitUntilShown();
        assertThat(detail.successMessage()).isEqualTo("Report updated successfully.");
        assertThat(detail.title()).isEqualTo("Blue umbrella");
        assertThat(detail.location()).isEqualTo("Canteen, near the door");
        assertThat(detail.status()).isEqualTo("Claimed");
    }

    @Test
    @DisplayName("TC-AUTO-11 Deleting a report asks for confirmation: Cancel keeps it, Delete removes it")
    void deleteReportWithConfirmation() {
        String email = TestData.uniqueEmail();
        ApiHelper api = ApiHelper.registeredUser("Asha Rao", email);
        api.createItem("Old charger", "USB-C charger", "Electronics", "Lab 3", "FOUND");
        api.createItem("Red backpack", "Backpack with notebooks", "Bags", "Main gate", "LOST");
        loginThroughUi(email);

        DashboardPage dashboard = new DashboardPage(driver).waitUntilShown();
        assertThat(dashboard.totalReports()).isEqualTo(2);

        dashboard.clickDelete("Old charger");
        assertThat(dashboard.confirmDialogText()).contains("\"Old charger\" will be removed permanently");
        dashboard.cancelDelete();
        assertThat(dashboard.reportTitles()).containsExactly("Red backpack", "Old charger");

        dashboard.clickDelete("Old charger");
        dashboard.confirmDelete();

        assertThat(dashboard.successMessage()).isEqualTo("Report deleted.");
        assertThat(dashboard.reportTitles()).containsExactly("Red backpack");
        assertThat(dashboard.totalReports()).isEqualTo(1);
    }

    @Test
    @DisplayName("TC-AUTO-12 Marking a report as claimed on the dashboard updates the counter")
    void markClaimedOnDashboard() {
        String email = TestData.uniqueEmail();
        ApiHelper api = ApiHelper.registeredUser("Asha Rao", email);
        api.createItem("House keys", "Three keys on a ring", "Keys", "Bus stand", "FOUND");
        loginThroughUi(email);

        DashboardPage dashboard = new DashboardPage(driver).waitUntilShown();
        assertThat(dashboard.claimedReports()).isZero();

        dashboard.markClaimed("House keys");

        assertThat(dashboard.claimedReports()).isEqualTo(1);
        assertThat(dashboard.successMessage()).isEqualTo("Marked as claimed.");
    }

    @Test
    @DisplayName("TC-AUTO-13 The detail page shows different things to a visitor, another user and the owner")
    void detailPageDependsOnWhoIsLooking() {
        String ownerEmail = TestData.uniqueEmail();
        String otherEmail = TestData.uniqueEmail();
        ApiHelper owner = ApiHelper.registeredUser("Asha Rao", ownerEmail);
        ApiHelper.registeredUser("Ravi Kumar", otherEmail);
        long itemId = owner.createItem("Passport", "Indian passport in a brown cover", "Documents", "Airport", "LOST");

        // 1. Visitor who is not logged in
        ItemDetailPage detail = new ItemDetailPage(driver).open(itemId);
        assertThat(detail.reporter()).isEqualTo("Asha Rao");
        assertThat(detail.hasLoginToContactButton()).isTrue();
        assertThat(detail.showsContactEmail()).isFalse();
        assertThat(detail.hasOwnerButtons()).isFalse();

        // 2. Another logged-in user
        loginThroughUi(otherEmail);
        detail.open(itemId);
        assertThat(detail.contactEmail()).isEqualTo(ownerEmail);
        assertThat(detail.hasOwnerButtons()).isFalse();

        // ...who also cannot open the edit form by typing its address
        ItemFormPage form = new ItemFormPage(driver);
        driver.get(com.kishore.findit.ui.support.TestConfig.BASE_URL + "/items/" + itemId + "/edit");
        assertThat(form.showsNotYourReport()).isTrue();

        // 3. The owner
        form.logout();
        loginThroughUi(ownerEmail);
        detail.open(itemId);
        assertThat(detail.hasOwnerButtons()).isTrue();
    }
}
