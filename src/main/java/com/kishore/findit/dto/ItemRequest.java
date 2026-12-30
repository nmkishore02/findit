package com.kishore.findit.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

/**
 * The data a client is allowed to send when creating or updating an item.
 * Anything not listed here (id, owner, timestamps) cannot be set by the client.
 */
public class ItemRequest {

    @NotBlank(message = "Title is required")
    @Size(min = 3, max = 100, message = "Title must be between 3 and 100 characters")
    private String title;

    @NotBlank(message = "Description is required")
    @Size(max = 1000, message = "Description cannot exceed 1000 characters")
    private String description;

    @NotBlank(message = "Category is required")
    @Pattern(regexp = "(?i)\\s*(Electronics|Accessories|Documents|Clothing|Keys|Bags|Other)\\s*",
            message = "Category must be one of: Electronics, Accessories, Documents, Clothing, Keys, Bags, Other")
    private String category;

    @NotBlank(message = "Location is required")
    @Size(max = 200, message = "Location cannot exceed 200 characters")
    private String location;

    @NotBlank(message = "Item type is required")
    @Pattern(regexp = "(?i)\\s*(LOST|FOUND)\\s*", message = "Item type must be LOST or FOUND")
    private String itemType;

    /** Optional. A new report defaults to AVAILABLE. */
    @Pattern(regexp = "(?i)\\s*(AVAILABLE|CLAIMED)\\s*", message = "Status must be AVAILABLE or CLAIMED")
    private String status;

    /** Optional. The day the item was lost or found. */
    @PastOrPresent(message = "Date cannot be in the future")
    private LocalDate dateOccurred;

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public String getLocation() {
        return location;
    }

    public void setLocation(String location) {
        this.location = location;
    }

    public String getItemType() {
        return itemType;
    }

    public void setItemType(String itemType) {
        this.itemType = itemType;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public LocalDate getDateOccurred() {
        return dateOccurred;
    }

    public void setDateOccurred(LocalDate dateOccurred) {
        this.dateOccurred = dateOccurred;
    }
}
