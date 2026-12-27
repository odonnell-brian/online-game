package com.brian.onlinegame.model;

import jakarta.validation.constraints.NotNull;

/** A login attempt. It does not repeat the registration rules: a name or password that breaks them just fails to log in. */
public record LoginRequest(@NotNull String username, @NotNull String password) {

    /** Leaves out the password, which the generated version would print. */
    @Override
    public String toString() {
        return "LoginRequest[username=" + username + "]";
    }
}
