package com.kishore.findit;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.http.HttpHeaders;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.startsWith;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Automated API tests. Each test sends real HTTP-style requests through the
 * whole application (security filters -> controller -> service -> database)
 * using MockMvc and an in-memory H2 database.
 *
 * Run with:  ./mvnw test
 *
 * The test names match the IDs in docs/TEST_CASES.md.
 */
@SpringBootTest
@AutoConfigureMockMvc
class FindItApiTests {

    private static final AtomicInteger COUNTER = new AtomicInteger();
    private static final String PASSWORD = "Password@123";

    @Autowired
    private MockMvc mockMvc;

    // ------------------------------------------------------------------ helpers

    private static String uniqueEmail() {
        return "user" + COUNTER.incrementAndGet() + "@example.com";
    }

    private static String registerJson(String name, String email, String password) {
        return """
                {"name":"%s","email":"%s","password":"%s"}
                """.formatted(name, email, password);
    }

    private static String loginJson(String email, String password) {
        return """
                {"email":"%s","password":"%s"}
                """.formatted(email, password);
    }

    private static String itemJson(String title, String description, String category,
                                   String location, String itemType, String status) {
        return """
                {"title":"%s","description":"%s","category":"%s",
                 "location":"%s","itemType":"%s","status":"%s"}
                """.formatted(title, description, category, location, itemType, status);
    }

    private void register(String name, String email) throws Exception {
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registerJson(name, email, PASSWORD)))
                .andExpect(status().isCreated());
    }

    /** Logs in and returns the session, which plays the role of the browser cookie. */
    private MockHttpSession login(String email) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginJson(email, PASSWORD)))
                .andExpect(status().isOk())
                .andReturn();
        return (MockHttpSession) result.getRequest().getSession(false);
    }

    private MockHttpSession registerAndLogin(String name) throws Exception {
        String email = uniqueEmail();
        register(name, email);
        return login(email);
    }

    private long createItem(MockHttpSession session, String json) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/items")
                        .session(session)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isCreated())
                .andReturn();
        String body = result.getResponse().getContentAsString();
        String idText = body.replaceAll("(?s).*?\"id\":(\\d+).*", "$1");
        return Long.parseLong(idText);
    }

    /** The first bytes of a real PNG file followed by filler. Enough for the server's type check. */
    private static byte[] pngBytes(int totalSize) {
        byte[] bytes = new byte[Math.max(totalSize, 16)];
        byte[] signature = {(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A};
        System.arraycopy(signature, 0, bytes, 0, signature.length);
        return bytes;
    }

    private static MockMultipartFile pngFile(int size) {
        return new MockMultipartFile("file", "photo.png", "image/png", pngBytes(size));
    }

    private static long storedImageCount() throws Exception {
        Path directory = Paths.get("target/test-uploads");
        if (!Files.isDirectory(directory)) {
            return 0;
        }
        try (Stream<Path> files = Files.list(directory)) {
            return files.count();
        }
    }

    // ----------------------------------------------------------------- health

    @Test
    @DisplayName("TC-GEN-01 Health endpoint is public and reports UP")
    void healthEndpointIsPublic() throws Exception {
        mockMvc.perform(get("/api/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));
    }

    // ----------------------------------------------------------- registration

    @Nested
    @DisplayName("Registration")
    class Registration {

        @Test
        @DisplayName("TC-AUTH-01 Register with valid data returns 201 and never returns the password")
        void registerWithValidData() throws Exception {
            String email = uniqueEmail();

            mockMvc.perform(post("/api/auth/register")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(registerJson("Asha Rao", email, PASSWORD)))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.message").value("Registration successful"))
                    .andExpect(jsonPath("$.id").isNumber())
                    .andExpect(jsonPath("$.email").value(email))
                    .andExpect(jsonPath("$.password").doesNotExist());
        }

        @Test
        @DisplayName("TC-AUTH-02 Duplicate email returns 409")
        void duplicateEmailIsRejected() throws Exception {
            String email = uniqueEmail();
            register("First User", email);

            mockMvc.perform(post("/api/auth/register")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(registerJson("Second User", email, PASSWORD)))
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.message").value("Email is already registered"));
        }

        @Test
        @DisplayName("TC-AUTH-03 Duplicate email check ignores upper/lower case")
        void duplicateEmailIsCaseInsensitive() throws Exception {
            String email = uniqueEmail();
            register("First User", email);

            mockMvc.perform(post("/api/auth/register")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(registerJson("Second User", email.toUpperCase(), PASSWORD)))
                    .andExpect(status().isConflict());
        }

        @Test
        @DisplayName("TC-AUTH-04 Invalid email format returns 400 with a field error")
        void invalidEmailIsRejected() throws Exception {
            mockMvc.perform(post("/api/auth/register")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(registerJson("Asha Rao", "not-an-email", PASSWORD)))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.fieldErrors.email").exists());
        }

        @Test
        @DisplayName("TC-AUTH-05 Password shorter than 8 characters returns 400")
        void shortPasswordIsRejected() throws Exception {
            mockMvc.perform(post("/api/auth/register")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(registerJson("Asha Rao", uniqueEmail(), "short")))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.fieldErrors.password").exists());
        }

        @Test
        @DisplayName("TC-AUTH-06 Empty body fields return 400 listing every missing field")
        void blankFieldsAreRejected() throws Exception {
            mockMvc.perform(post("/api/auth/register")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{}"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.fieldErrors.name").exists())
                    .andExpect(jsonPath("$.fieldErrors.email").exists())
                    .andExpect(jsonPath("$.fieldErrors.password").exists());
        }

        @Test
        @DisplayName("TC-AUTH-07 Malformed JSON returns 400, not 500")
        void malformedJsonIsRejected() throws Exception {
            mockMvc.perform(post("/api/auth/register")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{ this is not json"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.message").exists());
        }
    }

    // ------------------------------------------------------- login and session

    @Nested
    @DisplayName("Login, session and logout")
    class LoginAndSession {

        @Test
        @DisplayName("TC-AUTH-08 Login with valid credentials returns 200 and the user")
        void loginWithValidCredentials() throws Exception {
            String email = uniqueEmail();
            register("Asha Rao", email);

            mockMvc.perform(post("/api/auth/login")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(loginJson(email, PASSWORD)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.message").value("Login successful"))
                    .andExpect(jsonPath("$.name").value("Asha Rao"))
                    .andExpect(jsonPath("$.password").doesNotExist());
        }

        @Test
        @DisplayName("TC-AUTH-09 Wrong password returns 401")
        void wrongPasswordIsRejected() throws Exception {
            String email = uniqueEmail();
            register("Asha Rao", email);

            mockMvc.perform(post("/api/auth/login")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(loginJson(email, "WrongPassword1")))
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.message").value("Invalid email or password"));
        }

        @Test
        @DisplayName("TC-AUTH-10 Unknown email returns the same 401 message as a wrong password")
        void unknownEmailIsRejected() throws Exception {
            mockMvc.perform(post("/api/auth/login")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(loginJson("nobody-here@example.com", PASSWORD)))
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.message").value("Invalid email or password"));
        }

        @Test
        @DisplayName("TC-AUTH-11 Login works when the email is typed in a different case")
        void loginIsCaseInsensitiveForEmail() throws Exception {
            String email = uniqueEmail();
            register("Asha Rao", email);

            mockMvc.perform(post("/api/auth/login")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(loginJson(email.toUpperCase(), PASSWORD)))
                    .andExpect(status().isOk());
        }

        @Test
        @DisplayName("TC-AUTH-12 /me returns the profile when logged in")
        void currentUserWhenLoggedIn() throws Exception {
            String email = uniqueEmail();
            register("Asha Rao", email);
            MockHttpSession session = login(email);

            mockMvc.perform(get("/api/auth/me").session(session))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.email").value(email))
                    .andExpect(jsonPath("$.name").value("Asha Rao"))
                    .andExpect(jsonPath("$.password").doesNotExist());
        }

        @Test
        @DisplayName("TC-AUTH-13 /me returns 401 when not logged in")
        void currentUserWhenAnonymous() throws Exception {
            mockMvc.perform(get("/api/auth/me"))
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.message").value("You must be logged in to do this"));
        }

        @Test
        @DisplayName("TC-AUTH-14 After logout the old session no longer works")
        void logoutEndsTheSession() throws Exception {
            MockHttpSession session = registerAndLogin("Asha Rao");

            mockMvc.perform(post("/api/auth/logout").session(session))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.message").value("Logout successful"));

            mockMvc.perform(get("/api/auth/me").session(session))
                    .andExpect(status().isUnauthorized());
        }
    }

    // ------------------------------------------------------------- item CRUD

    @Nested
    @DisplayName("Item create, read, update, delete")
    class ItemCrud {

        @Test
        @DisplayName("TC-ITEM-01 Logged-in user creates a LOST report (201)")
        void createLostItem() throws Exception {
            MockHttpSession session = registerAndLogin("Asha Rao");

            mockMvc.perform(post("/api/items")
                            .session(session)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(itemJson("Black wallet", "Leather wallet with college ID",
                                    "Accessories", "College library", "LOST", "AVAILABLE")))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.id").isNumber())
                    .andExpect(jsonPath("$.itemType").value("LOST"))
                    .andExpect(jsonPath("$.status").value("AVAILABLE"))
                    .andExpect(jsonPath("$.reporterName").value("Asha Rao"))
                    .andExpect(jsonPath("$.ownedByCurrentUser").value(true))
                    .andExpect(jsonPath("$.createdAt").exists());
        }

        @Test
        @DisplayName("TC-ITEM-02 Logged-in user creates a FOUND report; status defaults to AVAILABLE")
        void createFoundItemWithDefaultStatus() throws Exception {
            MockHttpSession session = registerAndLogin("Ravi Kumar");

            mockMvc.perform(post("/api/items")
                            .session(session)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"title":"Car keys","description":"Two keys on a red ring",
                                     "category":"keys","location":"Bus stand","itemType":"found"}
                                    """))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.itemType").value("FOUND"))
                    .andExpect(jsonPath("$.category").value("Keys"))
                    .andExpect(jsonPath("$.status").value("AVAILABLE"));
        }

        @Test
        @DisplayName("TC-ITEM-03 Creating an item without login returns 401")
        void createItemRequiresLogin() throws Exception {
            mockMvc.perform(post("/api/items")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(itemJson("Black wallet", "Leather wallet", "Accessories",
                                    "Library", "LOST", "AVAILABLE")))
                    .andExpect(status().isUnauthorized());
        }

        @Test
        @DisplayName("TC-ITEM-04 Missing required fields return 400 with field errors")
        void createItemValidatesRequiredFields() throws Exception {
            MockHttpSession session = registerAndLogin("Asha Rao");

            mockMvc.perform(post("/api/items")
                            .session(session)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{}"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.fieldErrors.title").exists())
                    .andExpect(jsonPath("$.fieldErrors.description").exists())
                    .andExpect(jsonPath("$.fieldErrors.category").exists())
                    .andExpect(jsonPath("$.fieldErrors.location").exists())
                    .andExpect(jsonPath("$.fieldErrors.itemType").exists());
        }

        @Test
        @DisplayName("TC-ITEM-05 Invalid item type, status and category return 400")
        void createItemValidatesAllowedValues() throws Exception {
            MockHttpSession session = registerAndLogin("Asha Rao");

            mockMvc.perform(post("/api/items")
                            .session(session)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(itemJson("Black wallet", "Leather wallet", "Spaceships",
                                    "Library", "STOLEN", "MISSING")))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.fieldErrors.itemType").value("Item type must be LOST or FOUND"))
                    .andExpect(jsonPath("$.fieldErrors.status").value("Status must be AVAILABLE or CLAIMED"))
                    .andExpect(jsonPath("$.fieldErrors.category").exists());
        }

        @Test
        @DisplayName("TC-ITEM-06 Title shorter than 3 characters returns 400 (boundary value)")
        void createItemValidatesTitleLength() throws Exception {
            MockHttpSession session = registerAndLogin("Asha Rao");

            mockMvc.perform(post("/api/items")
                            .session(session)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(itemJson("ab", "Leather wallet", "Accessories",
                                    "Library", "LOST", "AVAILABLE")))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.fieldErrors.title").exists());
        }

        @Test
        @DisplayName("TC-ITEM-07 A client cannot choose the id or owner of a new item")
        void clientCannotSetIdOrOwner() throws Exception {
            MockHttpSession session = registerAndLogin("Asha Rao");

            mockMvc.perform(post("/api/items")
                            .session(session)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"id":999999,"reporterName":"Somebody Else","owner":{"id":1},
                                     "title":"Blue umbrella","description":"Folding umbrella",
                                     "category":"Other","location":"Canteen","itemType":"FOUND"}
                                    """))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.id").value(not(999999)))
                    .andExpect(jsonPath("$.reporterName").value("Asha Rao"));
        }

        @Test
        @DisplayName("TC-ITEM-08 Anyone can view the item list and a single item")
        void viewingItemsIsPublic() throws Exception {
            MockHttpSession session = registerAndLogin("Asha Rao");
            long id = createItem(session, itemJson("Red backpack", "Backpack with notebooks",
                    "Bags", "Main gate", "LOST", "AVAILABLE"));

            mockMvc.perform(get("/api/items"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.items[*].title").value(hasItem("Red backpack")));

            mockMvc.perform(get("/api/items/" + id))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.title").value("Red backpack"))
                    .andExpect(jsonPath("$.reporterName").value("Asha Rao"));
        }

        @Test
        @DisplayName("TC-ITEM-09 Contact email is hidden from anonymous visitors and shown to logged-in users")
        void contactEmailOnlyForLoggedInUsers() throws Exception {
            MockHttpSession owner = registerAndLogin("Asha Rao");
            MockHttpSession otherUser = registerAndLogin("Ravi Kumar");
            long id = createItem(owner, itemJson("Silver watch", "Analog watch with steel strap",
                    "Accessories", "Gym", "FOUND", "AVAILABLE"));

            mockMvc.perform(get("/api/items/" + id))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.contactEmail").value(nullValue()))
                    .andExpect(jsonPath("$.ownedByCurrentUser").value(false));

            mockMvc.perform(get("/api/items/" + id).session(otherUser))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.contactEmail").isString())
                    .andExpect(jsonPath("$.ownedByCurrentUser").value(false));
        }

        @Test
        @DisplayName("TC-ITEM-10 Unknown item id returns 404 with a clear message")
        void unknownItemReturns404() throws Exception {
            mockMvc.perform(get("/api/items/99999999"))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.message").value("Item not found with ID: 99999999"));
        }

        @Test
        @DisplayName("TC-ITEM-11 Non-numeric item id returns 400")
        void nonNumericItemIdReturns400() throws Exception {
            mockMvc.perform(get("/api/items/abc"))
                    .andExpect(status().isBadRequest());
        }

        @Test
        @DisplayName("TC-ITEM-12 Owner can update their item, including marking it CLAIMED")
        void ownerCanUpdateItem() throws Exception {
            MockHttpSession session = registerAndLogin("Asha Rao");
            long id = createItem(session, itemJson("Blck walet", "Lether wallet", "Accessories",
                    "Library", "LOST", "AVAILABLE"));

            mockMvc.perform(put("/api/items/" + id)
                            .session(session)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(itemJson("Black wallet", "Leather wallet with ID card",
                                    "Accessories", "Library, 2nd floor", "LOST", "CLAIMED")))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.id").value((int) id))
                    .andExpect(jsonPath("$.title").value("Black wallet"))
                    .andExpect(jsonPath("$.location").value("Library, 2nd floor"))
                    .andExpect(jsonPath("$.status").value("CLAIMED"));

            mockMvc.perform(get("/api/items/" + id))
                    .andExpect(jsonPath("$.status").value("CLAIMED"));
        }

        @Test
        @DisplayName("TC-ITEM-13 Updating with invalid data returns 400 and keeps the old data")
        void updateValidatesData() throws Exception {
            MockHttpSession session = registerAndLogin("Asha Rao");
            long id = createItem(session, itemJson("Black wallet", "Leather wallet", "Accessories",
                    "Library", "LOST", "AVAILABLE"));

            mockMvc.perform(put("/api/items/" + id)
                            .session(session)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(itemJson("", "Leather wallet", "Accessories",
                                    "Library", "LOST", "AVAILABLE")))
                    .andExpect(status().isBadRequest());

            mockMvc.perform(get("/api/items/" + id))
                    .andExpect(jsonPath("$.title").value("Black wallet"));
        }

        @Test
        @DisplayName("TC-ITEM-14 Owner can delete their item; it is then gone (204 then 404)")
        void ownerCanDeleteItem() throws Exception {
            MockHttpSession session = registerAndLogin("Asha Rao");
            long id = createItem(session, itemJson("Old charger", "USB-C charger", "Electronics",
                    "Lab 3", "FOUND", "AVAILABLE"));

            mockMvc.perform(delete("/api/items/" + id).session(session))
                    .andExpect(status().isNoContent());

            mockMvc.perform(get("/api/items/" + id))
                    .andExpect(status().isNotFound());
        }

        @Test
        @DisplayName("TC-ITEM-15 /api/items/mine returns only the logged-in user's reports")
        void myItemsReturnsOnlyOwnReports() throws Exception {
            MockHttpSession asha = registerAndLogin("Asha Rao");
            MockHttpSession ravi = registerAndLogin("Ravi Kumar");
            createItem(asha, itemJson("Asha phone", "Android phone", "Electronics",
                    "Hostel", "LOST", "AVAILABLE"));
            createItem(ravi, itemJson("Ravi bottle", "Steel bottle", "Other",
                    "Ground", "LOST", "AVAILABLE"));

            mockMvc.perform(get("/api/items/mine").session(asha))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$", hasSize(1)))
                    .andExpect(jsonPath("$[0].title").value("Asha phone"))
                    .andExpect(jsonPath("$[0].ownedByCurrentUser").value(true));
        }
    }

    // ---------------------------------------------------------- authorization

    @Nested
    @DisplayName("Unauthorized access")
    class UnauthorizedAccess {

        @Test
        @DisplayName("TC-SEC-01 Updating an item without login returns 401")
        void updateRequiresLogin() throws Exception {
            MockHttpSession owner = registerAndLogin("Asha Rao");
            long id = createItem(owner, itemJson("Black wallet", "Leather wallet", "Accessories",
                    "Library", "LOST", "AVAILABLE"));

            mockMvc.perform(put("/api/items/" + id)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(itemJson("Hacked", "Hacked", "Other", "Nowhere", "LOST", "CLAIMED")))
                    .andExpect(status().isUnauthorized());
        }

        @Test
        @DisplayName("TC-SEC-02 Deleting an item without login returns 401")
        void deleteRequiresLogin() throws Exception {
            MockHttpSession owner = registerAndLogin("Asha Rao");
            long id = createItem(owner, itemJson("Black wallet", "Leather wallet", "Accessories",
                    "Library", "LOST", "AVAILABLE"));

            mockMvc.perform(delete("/api/items/" + id))
                    .andExpect(status().isUnauthorized());

            mockMvc.perform(get("/api/items/" + id))
                    .andExpect(status().isOk());
        }

        @Test
        @DisplayName("TC-SEC-03 A different user cannot update someone else's item (403)")
        void otherUserCannotUpdate() throws Exception {
            MockHttpSession owner = registerAndLogin("Asha Rao");
            MockHttpSession attacker = registerAndLogin("Ravi Kumar");
            long id = createItem(owner, itemJson("Black wallet", "Leather wallet", "Accessories",
                    "Library", "LOST", "AVAILABLE"));

            mockMvc.perform(put("/api/items/" + id)
                            .session(attacker)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(itemJson("Hacked", "Hacked", "Other", "Nowhere", "LOST", "CLAIMED")))
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.message").value("You can only edit items that you reported"));

            mockMvc.perform(get("/api/items/" + id))
                    .andExpect(jsonPath("$.title").value("Black wallet"));
        }

        @Test
        @DisplayName("TC-SEC-04 A different user cannot delete someone else's item (403)")
        void otherUserCannotDelete() throws Exception {
            MockHttpSession owner = registerAndLogin("Asha Rao");
            MockHttpSession attacker = registerAndLogin("Ravi Kumar");
            long id = createItem(owner, itemJson("Black wallet", "Leather wallet", "Accessories",
                    "Library", "LOST", "AVAILABLE"));

            mockMvc.perform(delete("/api/items/" + id).session(attacker))
                    .andExpect(status().isForbidden());

            mockMvc.perform(get("/api/items/" + id))
                    .andExpect(status().isOk());
        }

        @Test
        @DisplayName("TC-SEC-05 /api/items/mine without login returns 401")
        void myItemsRequiresLogin() throws Exception {
            mockMvc.perform(get("/api/items/mine"))
                    .andExpect(status().isUnauthorized());
        }

        @Test
        @DisplayName("TC-SEC-06 CORS allows the FindIt frontend origin and rejects other origins")
        void corsAllowsOnlyTheFrontend() throws Exception {
            mockMvc.perform(options("/api/items")
                            .header("Origin", "http://localhost:5173")
                            .header("Access-Control-Request-Method", "POST"))
                    .andExpect(status().isOk())
                    .andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:5173"))
                    .andExpect(header().string("Access-Control-Allow-Credentials", "true"));

            mockMvc.perform(options("/api/items")
                            .header("Origin", "http://evil.example.com")
                            .header("Access-Control-Request-Method", "POST"))
                    .andExpect(status().isForbidden());
        }
    }

    // ---------------------------------------------------- search and filtering

    @Nested
    @DisplayName("Search and filtering")
    class SearchAndFiltering {

        @Test
        @DisplayName("TC-SRCH-01 Keyword matches the title (case-insensitive, partial)")
        void searchByTitle() throws Exception {
            MockHttpSession session = registerAndLogin("Asha Rao");
            createItem(session, itemJson("Zebrawood Guitar", "Six string acoustic", "Other",
                    "Music room", "LOST", "AVAILABLE"));

            mockMvc.perform(get("/api/items").param("keyword", "zebraWOOD"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.items", hasSize(1)))
                    .andExpect(jsonPath("$.items[0].title").value("Zebrawood Guitar"));
        }

        @Test
        @DisplayName("TC-SRCH-02 Keyword matches the description")
        void searchByDescription() throws Exception {
            MockHttpSession session = registerAndLogin("Asha Rao");
            createItem(session, itemJson("Pencil case", "Has a quokkasticker on the lid", "Other",
                    "Room 12", "FOUND", "AVAILABLE"));

            mockMvc.perform(get("/api/items").param("keyword", "quokkasticker"))
                    .andExpect(jsonPath("$.items", hasSize(1)))
                    .andExpect(jsonPath("$.items[0].title").value("Pencil case"));
        }

        @Test
        @DisplayName("TC-SRCH-03 Keyword matches the location")
        void searchByLocation() throws Exception {
            MockHttpSession session = registerAndLogin("Asha Rao");
            createItem(session, itemJson("Spectacles", "Black frame", "Accessories",
                    "Xylophone Auditorium", "FOUND", "AVAILABLE"));

            mockMvc.perform(get("/api/items").param("keyword", "xylophone audit"))
                    .andExpect(jsonPath("$.items", hasSize(1)))
                    .andExpect(jsonPath("$.items[0].location").value("Xylophone Auditorium"));
        }

        @Test
        @DisplayName("TC-SRCH-04 Keyword with no match returns 200 and an empty list")
        void searchWithNoMatch() throws Exception {
            mockMvc.perform(get("/api/items").param("keyword", "no-such-item-qwertyuiop"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.items", hasSize(0)));
        }

        @Test
        @DisplayName("TC-SRCH-05 Filter by item type returns only that type")
        void filterByItemType() throws Exception {
            MockHttpSession session = registerAndLogin("Asha Rao");
            createItem(session, itemJson("Lost ring", "Gold ring", "Accessories", "Park", "LOST", "AVAILABLE"));
            createItem(session, itemJson("Found ring", "Silver ring", "Accessories", "Park", "FOUND", "AVAILABLE"));

            mockMvc.perform(get("/api/items").param("itemType", "FOUND"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.items", hasSize(greaterThanOrEqualTo(1))))
                    .andExpect(jsonPath("$.items[*].itemType").value(everyItem(is("FOUND"))));
        }

        @Test
        @DisplayName("TC-SRCH-06 Filter by category returns only that category")
        void filterByCategory() throws Exception {
            MockHttpSession session = registerAndLogin("Asha Rao");
            createItem(session, itemJson("Passport", "Indian passport", "Documents", "Airport", "LOST", "AVAILABLE"));

            mockMvc.perform(get("/api/items").param("category", "documents"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.items", hasSize(greaterThanOrEqualTo(1))))
                    .andExpect(jsonPath("$.items[*].category").value(everyItem(is("Documents"))));
        }

        @Test
        @DisplayName("TC-SRCH-07 Filter by status returns only that status")
        void filterByStatus() throws Exception {
            MockHttpSession session = registerAndLogin("Asha Rao");
            createItem(session, itemJson("Returned cap", "Blue cap", "Clothing", "Stadium", "FOUND", "CLAIMED"));

            mockMvc.perform(get("/api/items").param("status", "CLAIMED"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.items", hasSize(greaterThanOrEqualTo(1))))
                    .andExpect(jsonPath("$.items[*].status").value(everyItem(is("CLAIMED"))));
        }

        @Test
        @DisplayName("TC-SRCH-08 Keyword and all three filters work together (AND)")
        void combinedSearchAndFilters() throws Exception {
            MockHttpSession session = registerAndLogin("Asha Rao");
            createItem(session, itemJson("Narwhalphone X", "Cracked screen", "Electronics",
                    "Metro station", "LOST", "AVAILABLE"));
            createItem(session, itemJson("Narwhalphone Y", "Blue cover", "Electronics",
                    "Metro station", "FOUND", "AVAILABLE"));
            createItem(session, itemJson("Narwhalphone case", "Empty case", "Accessories",
                    "Metro station", "LOST", "AVAILABLE"));

            mockMvc.perform(get("/api/items")
                            .param("keyword", "narwhalphone")
                            .param("itemType", "LOST")
                            .param("category", "Electronics")
                            .param("status", "AVAILABLE"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.items", hasSize(1)))
                    .andExpect(jsonPath("$.items[0].title").value("Narwhalphone X"));
        }

        @Test
        @DisplayName("TC-SRCH-09 Invalid filter value returns 400")
        void invalidFilterValueIsRejected() throws Exception {
            mockMvc.perform(get("/api/items").param("itemType", "STOLEN"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.message").value("Item type must be LOST or FOUND"));
        }

        @Test
        @DisplayName("TC-SRCH-10 The % character is searched literally, not as a wildcard")
        void percentSignIsNotAWildcard() throws Exception {
            MockHttpSession session = registerAndLogin("Asha Rao");
            createItem(session, itemJson("Plain notebook", "Nothing special", "Other",
                    "Desk", "LOST", "AVAILABLE"));

            mockMvc.perform(get("/api/items").param("keyword", "%"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.items", hasSize(0)));
        }

        @Test
        @DisplayName("TC-SRCH-11 The older /api/items/search endpoint still works")
        void legacySearchEndpoint() throws Exception {
            MockHttpSession session = registerAndLogin("Asha Rao");
            createItem(session, itemJson("Okapiumbrella", "Striped", "Other",
                    "Bus stop", "FOUND", "AVAILABLE"));

            mockMvc.perform(get("/api/items/search").param("keyword", "okapiumbrella"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.items", hasSize(1)));
        }

        @Test
        @DisplayName("TC-SRCH-12 Stats endpoint returns counts that add up")
        void statsEndpoint() throws Exception {
            MockHttpSession session = registerAndLogin("Asha Rao");
            createItem(session, itemJson("Stat item", "For counting", "Other", "Here", "LOST", "AVAILABLE"));

            mockMvc.perform(get("/api/items/stats"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.total").value(greaterThanOrEqualTo(1)))
                    .andExpect(jsonPath("$.lost").value(greaterThanOrEqualTo(1)))
                    .andExpect(jsonPath("$.found").isNumber())
                    .andExpect(jsonPath("$.available").isNumber())
                    .andExpect(jsonPath("$.claimed").isNumber());
        }
    }

    // -------------------------------------------------------------- pagination

    @Nested
    @DisplayName("Pagination")
    class Pagination {

        private void createFive(MockHttpSession session, String word) throws Exception {
            for (int number = 1; number <= 5; number++) {
                createItem(session, itemJson(word + " " + number, "Pagination test item", "Other",
                        "Shelf " + number, "LOST", "AVAILABLE"));
            }
        }

        @Test
        @DisplayName("TC-PAGE-01 First page returns 'size' items and the correct totals")
        void firstPage() throws Exception {
            MockHttpSession session = registerAndLogin("Asha Rao");
            createFive(session, "Paginatrix");

            mockMvc.perform(get("/api/items").param("keyword", "paginatrix")
                            .param("page", "0").param("size", "2"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.items", hasSize(2)))
                    .andExpect(jsonPath("$.page").value(0))
                    .andExpect(jsonPath("$.size").value(2))
                    .andExpect(jsonPath("$.totalItems").value(5))
                    .andExpect(jsonPath("$.totalPages").value(3))
                    .andExpect(jsonPath("$.hasNext").value(true))
                    .andExpect(jsonPath("$.hasPrevious").value(false))
                    // Newest first
                    .andExpect(jsonPath("$.items[0].title").value("Paginatrix 5"))
                    .andExpect(jsonPath("$.items[1].title").value("Paginatrix 4"));
        }

        @Test
        @DisplayName("TC-PAGE-02 Last page returns the remaining items and hasNext = false")
        void lastPage() throws Exception {
            MockHttpSession session = registerAndLogin("Asha Rao");
            createFive(session, "Lastpagium");

            mockMvc.perform(get("/api/items").param("keyword", "lastpagium")
                            .param("page", "2").param("size", "2"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.items", hasSize(1)))
                    .andExpect(jsonPath("$.items[0].title").value("Lastpagium 1"))
                    .andExpect(jsonPath("$.hasNext").value(false))
                    .andExpect(jsonPath("$.hasPrevious").value(true));
        }

        @Test
        @DisplayName("TC-PAGE-03 A page beyond the last one returns an empty list, not an error")
        void pageBeyondTheEnd() throws Exception {
            MockHttpSession session = registerAndLogin("Asha Rao");
            createFive(session, "Beyondium");

            mockMvc.perform(get("/api/items").param("keyword", "beyondium")
                            .param("page", "9").param("size", "2"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.items", hasSize(0)))
                    .andExpect(jsonPath("$.totalItems").value(5));
        }

        @Test
        @DisplayName("TC-PAGE-04 Without parameters the first page of 12 is returned")
        void defaultPageAndSize() throws Exception {
            mockMvc.perform(get("/api/items"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.page").value(0))
                    .andExpect(jsonPath("$.size").value(12));
        }

        @Test
        @DisplayName("TC-PAGE-05 Size 0, size 51 and a negative page are rejected (boundary values)")
        void invalidPageValuesAreRejected() throws Exception {
            mockMvc.perform(get("/api/items").param("size", "0"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.message").value("Size must be between 1 and 50"));

            mockMvc.perform(get("/api/items").param("size", "51"))
                    .andExpect(status().isBadRequest());

            mockMvc.perform(get("/api/items").param("size", "50"))
                    .andExpect(status().isOk());

            mockMvc.perform(get("/api/items").param("page", "-1"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.message").value("Page must be 0 or greater"));

            mockMvc.perform(get("/api/items").param("page", "abc"))
                    .andExpect(status().isBadRequest());
        }
    }

    // ------------------------------------------------------------- login limit

    @Nested
    @DisplayName("Login attempt limit")
    class LoginAttemptLimit {

        private void wrongPassword(String email, int times) throws Exception {
            for (int attempt = 1; attempt <= times; attempt++) {
                mockMvc.perform(post("/api/auth/login")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(loginJson(email, "WrongPassword1")))
                        .andExpect(status().isUnauthorized());
            }
        }

        @Test
        @DisplayName("TC-LOCK-01 After 5 wrong passwords even the correct password gets 429")
        void accountIsLockedAfterFiveFailures() throws Exception {
            String email = uniqueEmail();
            register("Asha Rao", email);

            wrongPassword(email, 5);

            mockMvc.perform(post("/api/auth/login")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(loginJson(email, PASSWORD)))
                    .andExpect(status().isTooManyRequests())
                    .andExpect(header().exists(HttpHeaders.RETRY_AFTER))
                    .andExpect(jsonPath("$.message").value(startsWith("Too many failed login attempts")));
        }

        @Test
        @DisplayName("TC-LOCK-02 Four wrong passwords do not lock the account (boundary value)")
        void fourFailuresDoNotLock() throws Exception {
            String email = uniqueEmail();
            register("Asha Rao", email);

            wrongPassword(email, 4);

            mockMvc.perform(post("/api/auth/login")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(loginJson(email, PASSWORD)))
                    .andExpect(status().isOk());
        }

        @Test
        @DisplayName("TC-LOCK-03 A successful login resets the failure count")
        void successResetsTheCount() throws Exception {
            String email = uniqueEmail();
            register("Asha Rao", email);

            wrongPassword(email, 4);
            login(email);
            wrongPassword(email, 4);

            mockMvc.perform(post("/api/auth/login")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(loginJson(email, PASSWORD)))
                    .andExpect(status().isOk());
        }

        @Test
        @DisplayName("TC-LOCK-04 Locking one email does not affect another user")
        void lockIsPerEmail() throws Exception {
            String lockedEmail = uniqueEmail();
            String otherEmail = uniqueEmail();
            register("Asha Rao", lockedEmail);
            register("Ravi Kumar", otherEmail);

            wrongPassword(lockedEmail, 5);

            mockMvc.perform(post("/api/auth/login")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(loginJson(otherEmail, PASSWORD)))
                    .andExpect(status().isOk());
        }
    }

    // ------------------------------------------------------------ item photos

    @Nested
    @DisplayName("Item photos")
    class ItemPhotos {

        private long newItem(MockHttpSession session) throws Exception {
            return createItem(session, itemJson("Camera bag", "Grey bag with a lens inside", "Bags",
                    "Photo lab", "FOUND", "AVAILABLE"));
        }

        @Test
        @DisplayName("TC-IMG-01 Owner uploads a PNG; the item gets an imageUrl and the photo can be downloaded")
        void ownerUploadsPhoto() throws Exception {
            MockHttpSession session = registerAndLogin("Asha Rao");
            long id = newItem(session);
            MockMultipartFile file = pngFile(2048);

            mockMvc.perform(multipart("/api/items/" + id + "/image").file(file).session(session))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.imageUrl").value(startsWith("/api/items/" + id + "/image?v=")));

            // Anyone can view the photo, like the item itself.
            mockMvc.perform(get("/api/items/" + id + "/image"))
                    .andExpect(status().isOk())
                    .andExpect(content().contentType(MediaType.IMAGE_PNG))
                    .andExpect(content().bytes(file.getBytes()));
        }

        @Test
        @DisplayName("TC-IMG-02 An item without a photo has imageUrl null and its image URL returns 404")
        void itemWithoutPhoto() throws Exception {
            MockHttpSession session = registerAndLogin("Asha Rao");
            long id = newItem(session);

            mockMvc.perform(get("/api/items/" + id))
                    .andExpect(jsonPath("$.imageUrl").value(nullValue()));

            mockMvc.perform(get("/api/items/" + id + "/image"))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.message").value("This item has no photo"));
        }

        @Test
        @DisplayName("TC-IMG-03 Uploading without login returns 401")
        void uploadRequiresLogin() throws Exception {
            MockHttpSession session = registerAndLogin("Asha Rao");
            long id = newItem(session);

            mockMvc.perform(multipart("/api/items/" + id + "/image").file(pngFile(1024)))
                    .andExpect(status().isUnauthorized());
        }

        @Test
        @DisplayName("TC-IMG-04 Another user cannot upload or remove a photo on someone else's item (403)")
        void otherUserCannotChangePhoto() throws Exception {
            MockHttpSession owner = registerAndLogin("Asha Rao");
            MockHttpSession other = registerAndLogin("Ravi Kumar");
            long id = newItem(owner);
            mockMvc.perform(multipart("/api/items/" + id + "/image").file(pngFile(1024)).session(owner))
                    .andExpect(status().isOk());

            mockMvc.perform(multipart("/api/items/" + id + "/image").file(pngFile(1024)).session(other))
                    .andExpect(status().isForbidden());

            mockMvc.perform(delete("/api/items/" + id + "/image").session(other))
                    .andExpect(status().isForbidden());

            mockMvc.perform(get("/api/items/" + id + "/image"))
                    .andExpect(status().isOk());
        }

        @Test
        @DisplayName("TC-IMG-05 A text file renamed to .png is rejected (the content is checked, not the name)")
        void fakeImageIsRejected() throws Exception {
            MockHttpSession session = registerAndLogin("Asha Rao");
            long id = newItem(session);
            MockMultipartFile fake = new MockMultipartFile("file", "virus.png", "image/png",
                    "<script>alert('not an image')</script>".getBytes(StandardCharsets.UTF_8));

            mockMvc.perform(multipart("/api/items/" + id + "/image").file(fake).session(session))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.message").value("Only JPEG, PNG or WebP images are allowed"));
        }

        @Test
        @DisplayName("TC-IMG-06 An empty file is rejected")
        void emptyFileIsRejected() throws Exception {
            MockHttpSession session = registerAndLogin("Asha Rao");
            long id = newItem(session);
            MockMultipartFile empty = new MockMultipartFile("file", "empty.png", "image/png", new byte[0]);

            mockMvc.perform(multipart("/api/items/" + id + "/image").file(empty).session(session))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.message").value("Please choose an image file"));
        }

        @Test
        @DisplayName("TC-IMG-07 Exactly 2 MB is accepted, 2 MB + 1 byte is rejected (boundary value)")
        void fileSizeLimit() throws Exception {
            MockHttpSession session = registerAndLogin("Asha Rao");
            long id = newItem(session);
            int twoMegabytes = 2 * 1024 * 1024;

            mockMvc.perform(multipart("/api/items/" + id + "/image")
                            .file(pngFile(twoMegabytes)).session(session))
                    .andExpect(status().isOk());

            mockMvc.perform(multipart("/api/items/" + id + "/image")
                            .file(pngFile(twoMegabytes + 1)).session(session))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.message").value("Image must be 2 MB or smaller"));
        }

        @Test
        @DisplayName("TC-IMG-08 Replacing a photo changes the imageUrl and does not leave the old file behind")
        void replacingPhotoRemovesTheOldFile() throws Exception {
            MockHttpSession session = registerAndLogin("Asha Rao");
            long id = newItem(session);

            String first = mockMvc.perform(multipart("/api/items/" + id + "/image")
                            .file(pngFile(1024)).session(session))
                    .andExpect(status().isOk())
                    .andReturn().getResponse().getContentAsString();
            long filesAfterFirst = storedImageCount();

            String second = mockMvc.perform(multipart("/api/items/" + id + "/image")
                            .file(pngFile(4096)).session(session))
                    .andExpect(status().isOk())
                    .andReturn().getResponse().getContentAsString();

            String firstUrl = first.replaceAll("(?s).*\"imageUrl\":\"([^\"]+)\".*", "$1");
            String secondUrl = second.replaceAll("(?s).*\"imageUrl\":\"([^\"]+)\".*", "$1");
            assertThat(secondUrl).isNotEqualTo(firstUrl);
            assertThat(storedImageCount()).isEqualTo(filesAfterFirst);
        }

        @Test
        @DisplayName("TC-IMG-09 Owner removes the photo; imageUrl becomes null and the file is deleted")
        void ownerRemovesPhoto() throws Exception {
            MockHttpSession session = registerAndLogin("Asha Rao");
            long id = newItem(session);
            mockMvc.perform(multipart("/api/items/" + id + "/image").file(pngFile(1024)).session(session))
                    .andExpect(status().isOk());
            long filesWithPhoto = storedImageCount();

            mockMvc.perform(delete("/api/items/" + id + "/image").session(session))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.imageUrl").value(nullValue()));

            mockMvc.perform(get("/api/items/" + id + "/image"))
                    .andExpect(status().isNotFound());
            assertThat(storedImageCount()).isEqualTo(filesWithPhoto - 1);
        }

        @Test
        @DisplayName("TC-IMG-10 Deleting an item also deletes its photo file")
        void deletingItemDeletesPhotoFile() throws Exception {
            MockHttpSession session = registerAndLogin("Asha Rao");
            long id = newItem(session);
            mockMvc.perform(multipart("/api/items/" + id + "/image").file(pngFile(1024)).session(session))
                    .andExpect(status().isOk());
            long filesWithPhoto = storedImageCount();

            mockMvc.perform(delete("/api/items/" + id).session(session))
                    .andExpect(status().isNoContent());

            assertThat(storedImageCount()).isEqualTo(filesWithPhoto - 1);
        }

        @Test
        @DisplayName("TC-IMG-11 Upload request without a file part returns 400")
        void missingFilePart() throws Exception {
            MockHttpSession session = registerAndLogin("Asha Rao");
            long id = newItem(session);

            mockMvc.perform(multipart("/api/items/" + id + "/image").session(session))
                    .andExpect(status().isBadRequest());
        }
    }
}
