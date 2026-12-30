package com.kishore.findit.ui.support;

import java.util.concurrent.atomic.AtomicInteger;

/** Creates values that are different on every call, so tests never clash with each other. */
public final class TestData {

    private static final long RUN_ID = System.currentTimeMillis();
    private static final AtomicInteger COUNTER = new AtomicInteger();

    private TestData() {
    }

    public static String uniqueEmail() {
        return "ui." + RUN_ID + "." + COUNTER.incrementAndGet() + "@example.com";
    }

    /** A made-up word such as "zq1767098765432x3" that no other item will contain. */
    public static String uniqueWord() {
        return "zq" + RUN_ID + "x" + COUNTER.incrementAndGet();
    }
}
