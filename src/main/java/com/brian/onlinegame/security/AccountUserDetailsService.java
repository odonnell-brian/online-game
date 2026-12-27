package com.brian.onlinegame.security;

import com.brian.onlinegame.entity.User;
import com.brian.onlinegame.entity.Usernames;
import com.brian.onlinegame.repository.UserRepository;

import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.util.Optional;

/**
 * Tells Spring Security how to find an account when someone logs in.
 */
@Service
public class AccountUserDetailsService implements UserDetailsService {

    private final UserRepository users;

    public AccountUserDetailsService(UserRepository users) {
        this.users = users;
    }

    /**
     * Finds an account, ignoring case. Spring Security checks the password afterwards, and keeps the returned object in the session.
     *
     * @throws UsernameNotFoundException if there is no such account
     */
    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        Optional<User> user = users.findByUsernameNormalized(Usernames.normalize(username));

        return user.map(u -> new LoggedInUser(u.getId(), u.getUsername(), u.getPasswordHash()))
                .orElseThrow(() -> new UsernameNotFoundException(username));
    }
}
