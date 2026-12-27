package com.brian.onlinegame.security;

import org.jspecify.annotations.Nullable;
import org.springframework.security.core.CredentialsContainer;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

/**
 * The person making a request. Spring Security keeps this in the session, so it holds only what later requests need.
 *
 * <p>The password hash is there while the password is being checked. Spring Security then erases it.
 */
public class LoggedInUser implements UserDetails, CredentialsContainer {

    private final UUID id;
    private final String username;
    private String passwordHash;

    public LoggedInUser(UUID id, String username, String passwordHash) {
        this.id = id;
        this.username = username;
        this.passwordHash = passwordHash;
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of();
    }

    @Override
    public @Nullable String getPassword() {
        return passwordHash;
    }

    @Override
    public String getUsername() {
        return username;
    }

    public UUID getId() {
        return id;
    }

    @Override
    public void eraseCredentials() {
        passwordHash = null;
    }
}
