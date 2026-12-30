package com.kishore.findit.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * What the API sends back for an item.
 *
 * contactEmail is only filled in for logged-in users, so email addresses are
 * not exposed to anonymous visitors. ownedByCurrentUser tells the frontend
 * whether to show the Edit and Delete buttons. imageUrl is the address of
 * the item's photo (null when there is none).
 */
public record ItemResponse(
        Long id,
        String title,
        String description,
        String category,
        String location,
        String itemType,
        String status,
        LocalDate dateOccurred,
        String imageUrl,
        Long reporterId,
        String reporterName,
        String contactEmail,
        boolean ownedByCurrentUser,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
}
