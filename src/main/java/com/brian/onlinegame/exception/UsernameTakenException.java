package com.brian.onlinegame.exception;

/** Thrown when someone registers a name that already exists, ignoring case. Mapped to 409. */
public class UsernameTakenException extends RuntimeException {

    public UsernameTakenException() {
        super("That username is already taken.");
    }
}
