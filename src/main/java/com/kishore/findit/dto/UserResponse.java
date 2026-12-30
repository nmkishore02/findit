package com.kishore.findit.dto;

import com.kishore.findit.model.User;

import java.time.LocalDateTime;

/** A user as returned by the API. The password is never included. */
public record UserResponse(Long id, String name, String email, LocalDateTime createdAt) {

    public static UserResponse from(User user) {
        return new UserResponse(user.getId(), user.getName(), user.getEmail(), user.getCreatedAt());
    }
}
