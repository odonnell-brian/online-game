package com.brian.onlinegame.model;

import com.brian.onlinegame.validation.MaxUtf8Bytes;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * A request to create an account.
 *
 * <p>The password limit is in bytes because BCrypt cannot use anything after byte 72.
 */
public record RegisterRequest(
        @NotNull @Pattern(regexp = "^[a-zA-Z0-9_]{3,20}$", message = "must be 3 to 20 letters, digits or underscores") String username,
        @NotNull @Size(min = 8, message = "must be at least {min} characters") @MaxUtf8Bytes(72) String password) {

    /** Leaves out the password, which the generated version would print. */
    @Override
    public String toString() {
        return "RegisterRequest[username=" + username + "]";
    }
}
