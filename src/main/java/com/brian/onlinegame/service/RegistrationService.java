package com.brian.onlinegame.service;

import com.brian.onlinegame.entity.User;
import com.brian.onlinegame.exception.UsernameTakenException;
import com.brian.onlinegame.repository.UserRepository;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

/**
 * Creates accounts.
 *
 * <p>The database decides whether a name is taken, because two signups at the same moment would both pass a check made here.
 */
@Service
public class RegistrationService {

    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;

    public RegistrationService(UserRepository users, PasswordEncoder passwordEncoder) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
    }

    /**
     * Saves a new account and returns it. The username and password have already been validated by {@code RegisterRequest}.
     *
     * @throws UsernameTakenException if the name exists, ignoring case
     */
    public User register(String username, String password) {
        try {
            return users.saveAndFlush(new User(username, passwordEncoder.encode(password)));
        } catch (DataIntegrityViolationException e) {
            if (UserRepository.isUsernameTaken(e)) {
                throw new UsernameTakenException();
            }

            throw e;
        }
    }
}
