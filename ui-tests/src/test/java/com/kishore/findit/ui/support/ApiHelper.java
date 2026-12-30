package com.kishore.findit.ui.support;

import java.net.CookieManager;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Prepares test data by calling the REST API directly.
 *
 * Why: a UI test should spend its time on the screen it is testing. To test
 * "delete a report" we do not need to click through the registration and
 * report forms again - we create the user and the report through the API in
 * milliseconds, then test only the delete screen in the browser.
 *
 * Each ApiHelper has its own cookie store, so it behaves like one logged-in user.
 */
public class ApiHelper {

    private static final Pattern ID = Pattern.compile("\"id\"\\s*:\\s*(\\d+)");

    private final HttpClient client = HttpClient.newBuilder()
            .cookieHandler(new CookieManager())
            .build();

    /** Registers a new user and logs in as that user. */
    public static ApiHelper registeredUser(String name, String email) {
        ApiHelper api = new ApiHelper();
        api.post("/api/auth/register",
                "{\"name\":\"%s\",\"email\":\"%s\",\"password\":\"%s\"}"
                        .formatted(name, email, TestConfig.PASSWORD), 201);
        api.post("/api/auth/login",
                "{\"email\":\"%s\",\"password\":\"%s\"}".formatted(email, TestConfig.PASSWORD), 200);
        return api;
    }

    /** Creates a report and returns its id. */
    public long createItem(String title, String description, String category,
                           String location, String itemType) {
        String body = post("/api/items",
                "{\"title\":\"%s\",\"description\":\"%s\",\"category\":\"%s\",\"location\":\"%s\",\"itemType\":\"%s\"}"
                        .formatted(title, description, category, location, itemType), 201);

        Matcher matcher = ID.matcher(body);
        if (!matcher.find()) {
            throw new IllegalStateException("No id in response: " + body);
        }
        return Long.parseLong(matcher.group(1));
    }

    private String post(String path, String json, int expectedStatus) {
        try {
            HttpRequest request = HttpRequest.newBuilder(URI.create(TestConfig.API_URL + path))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(json))
                    .build();

            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());

            if (response.statusCode() != expectedStatus) {
                throw new IllegalStateException("Test data setup failed: POST " + path + " returned "
                        + response.statusCode() + " " + response.body());
            }
            return response.body();
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(exception);
        } catch (java.io.IOException exception) {
            throw new IllegalStateException(
                    "Could not reach the backend at " + TestConfig.API_URL + ". Is it running?", exception);
        }
    }
}
