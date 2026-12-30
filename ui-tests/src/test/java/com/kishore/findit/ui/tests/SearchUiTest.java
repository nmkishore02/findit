package com.kishore.findit.ui.tests;

import com.kishore.findit.ui.pages.HomePage;
import com.kishore.findit.ui.pages.ItemDetailPage;
import com.kishore.findit.ui.support.ApiHelper;
import com.kishore.findit.ui.support.TestData;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Each test puts its own made-up word into the items it creates and then
 * searches for that word. That way the expected results are exact, no
 * matter what other data is already in the database.
 */
@DisplayName("Search, filters and pagination on the home page")
class SearchUiTest extends BaseUiTest {

    @Test
    @DisplayName("TC-AUTO-14 Searching shows only the reports that match the keyword")
    void searchByKeyword() {
        String word = TestData.uniqueWord();
        ApiHelper api = ApiHelper.registeredUser("Asha Rao", TestData.uniqueEmail());
        api.createItem("Guitar " + word, "Six string acoustic", "Other", "Music room", "LOST");
        api.createItem("Pencil case", "Sticker says " + word, "Other", "Room 12", "FOUND");
        api.createItem("Spectacles", "Black frame", "Accessories", "Hall " + word, "FOUND");
        api.createItem("Unrelated bottle", "Steel bottle", "Other", "Ground", "LOST");

        HomePage home = new HomePage(driver).open();
        home.search(word.toUpperCase()).waitForResultCount("3 items found");

        // Matches in the title, the description and the location; newest first.
        assertThat(home.cardTitles()).containsExactly("Spectacles", "Pencil case", "Guitar " + word);
    }

    @Test
    @DisplayName("TC-AUTO-15 Type, status and category filters narrow the search results")
    void filtersNarrowTheResults() {
        String word = TestData.uniqueWord();
        ApiHelper api = ApiHelper.registeredUser("Asha Rao", TestData.uniqueEmail());
        api.createItem("Phone " + word, "Cracked screen", "Electronics", "Metro station", "LOST");
        api.createItem("Tablet " + word, "Blue cover", "Electronics", "Metro station", "FOUND");
        api.createItem("Wallet " + word, "Brown leather", "Accessories", "Metro station", "LOST");

        HomePage home = new HomePage(driver).open();
        home.search(word).waitForResultCount("3 items found");

        home.filterByType("Lost items").waitForResultCount("2 items found");
        assertThat(home.cardTypes()).containsOnly("LOST ITEM");

        home.filterByCategory("Electronics").waitForResultCount("1 item found");
        assertThat(home.cardTitles()).containsExactly("Phone " + word);

        home.filterByStatus("Claimed").waitForResultCount("0 items found");
        assertThat(home.showsEmptyState()).isTrue();
        assertThat(home.emptyStateText()).contains("No matching items");

        home.resetFilters().search(word).waitForResultCount("3 items found");
    }

    @Test
    @DisplayName("TC-AUTO-16 Clicking a card opens that report's detail page")
    void openReportFromCard() {
        String word = TestData.uniqueWord();
        ApiHelper api = ApiHelper.registeredUser("Asha Rao", TestData.uniqueEmail());
        api.createItem("Laptop " + word, "Grey laptop with stickers", "Electronics", "Library", "LOST");

        HomePage home = new HomePage(driver).open();
        home.search(word).waitForResultCount("1 item found");
        home.openCard("Laptop " + word);

        ItemDetailPage detail = new ItemDetailPage(driver).waitUntilShown();
        assertThat(detail.title()).isEqualTo("Laptop " + word);
        assertThat(detail.type()).isEqualTo("LOST ITEM");
    }

    @Test
    @DisplayName("TC-AUTO-17 Results are split into pages of 9 with working Previous and Next buttons")
    void pagination() {
        String word = TestData.uniqueWord();
        ApiHelper api = ApiHelper.registeredUser("Asha Rao", TestData.uniqueEmail());
        for (int number = 1; number <= 11; number++) {
            api.createItem("Book " + number + " " + word, "Library book", "Other", "Shelf " + number, "FOUND");
        }

        HomePage home = new HomePage(driver).open();
        home.search(word).waitForResultCount("11 items found").waitForPageInfo("Page 1 of 2");

        assertThat(home.cardTitles()).hasSize(9);
        assertThat(home.cardTitles().get(0)).isEqualTo("Book 11 " + word);
        assertThat(home.previousButtonEnabled()).isFalse();
        assertThat(home.nextButtonEnabled()).isTrue();

        home.nextPage().waitForPageInfo("Page 2 of 2");
        assertThat(home.cardTitles()).containsExactly("Book 2 " + word, "Book 1 " + word);
        assertThat(home.nextButtonEnabled()).isFalse();
        assertThat(home.previousButtonEnabled()).isTrue();

        home.previousPage().waitForPageInfo("Page 1 of 2");
        assertThat(home.cardTitles()).hasSize(9);
    }

    @Test
    @DisplayName("TC-AUTO-18 Fewer results than one page shows no page buttons")
    void noPaginationForOnePage() {
        String word = TestData.uniqueWord();
        ApiHelper api = ApiHelper.registeredUser("Asha Rao", TestData.uniqueEmail());
        api.createItem("Cap " + word, "Blue cap", "Clothing", "Stadium", "FOUND");

        HomePage home = new HomePage(driver).open();
        home.search(word).waitForResultCount("1 item found");

        assertThat(home.hasPagination()).isFalse();
    }
}
