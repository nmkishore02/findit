package com.kishore.findit.ui.support;

/** Settings for a test run. Change them with -Dname=value on the command line. */
public final class TestConfig {

    public static final String BASE_URL = trimSlash(System.getProperty("baseUrl", "http://localhost:5173"));
    public static final String API_URL = trimSlash(System.getProperty("apiUrl", "http://localhost:8080"));
    public static final String BROWSER = System.getProperty("browser", "chrome").toLowerCase();
    public static final boolean HEADLESS = Boolean.parseBoolean(System.getProperty("headless", "true"));

    /** The password every test user is created with. */
    public static final String PASSWORD = "Password@123";

    private TestConfig() {
    }

    private static String trimSlash(String url) {
        return url.endsWith("/") ? url.substring(0, url.length() - 1) : url;
    }
}
