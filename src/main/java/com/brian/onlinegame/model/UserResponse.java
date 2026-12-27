package com.brian.onlinegame.model;

import com.brian.onlinegame.entity.User;
import com.brian.onlinegame.security.LoggedInUser;

import java.util.UUID;

/** The parts of an account that are safe to send to a client. */
public record UserResponse(UUID id, String username) {

    public static UserResponse from(User user) {
        return new UserResponse(user.getId(), user.getUsername());
    }

    public static UserResponse from(LoggedInUser user) {
        return new UserResponse(user.getId(), user.getUsername());
    }
}
