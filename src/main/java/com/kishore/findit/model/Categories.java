package com.kishore.findit.model;

import java.util.List;
import java.util.Optional;

/** The fixed list of item categories the application accepts. */
public final class Categories {

    public static final List<String> ALL = List.of(
            "Electronics",
            "Accessories",
            "Documents",
            "Clothing",
            "Keys",
            "Bags",
            "Other"
    );

    private Categories() {
    }

    /** Returns the category with its official spelling, e.g. "keys" -> "Keys". */
    public static Optional<String> normalize(String value) {
        if (value == null) {
            return Optional.empty();
        }
        String trimmed = value.trim();
        return ALL.stream()
                .filter(category -> category.equalsIgnoreCase(trimmed))
                .findFirst();
    }
}
