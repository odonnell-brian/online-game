package com.brian.onlinegame.model;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * A login attempt. It does not repeat the registration rules: a name or password that breaks them just fails to log in. The one exception
 * is the length of the username, because the login throttle keeps it in memory.
 */
public record LoginRequest(@NotNull @Size(max = 20, message = "must be at most {max} characters") String username, @NotNull String password) {

    /** Leaves out the password, which the generated version would print. */
    @Override
    public String toString() {
        return "LoginRequest[username=" + username + "]";
    }
}
