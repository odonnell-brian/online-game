package com.brian.onlinegame.entity;

import java.util.Locale;

/** The one place that decides when two usernames count as the same. */
public final class Usernames {

    private Usernames() {}

    /**
     * Returns the form of a username used for uniqueness and lookups.
     *
     * <p>{@link Locale#ROOT} keeps the result independent of the server's language. In a Turkish locale, "BRIAN" would otherwise become
     * "brıan", with a dotless i.
     */
    public static String normalize(String username) {
        return username.toLowerCase(Locale.ROOT);
    }
}
