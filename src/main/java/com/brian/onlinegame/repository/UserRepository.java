package com.brian.onlinegame.repository;

import com.brian.onlinegame.entity.User;
import com.brian.onlinegame.entity.Usernames;

import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserRepository extends JpaRepository<User, UUID> {

    /** The unique constraint on the normalized username, from {@code V1__create_users.sql}. */
    String USER_TAKEN_CONSTRAINT = "uq_username";

    /** Expects a name that has been through {@link Usernames#normalize}. */
    Optional<User> findByUsernameNormalized(String usernameNormalized);

    /** Whether a failed save means the username exists. Uses contains, because H2 adds the schema and index to the name. */
    static boolean isUsernameTaken(DataIntegrityViolationException e) {
        return e.getCause() instanceof ConstraintViolationException cve
            && cve.getConstraintName() != null
            && cve.getConstraintName().toLowerCase(Locale.ROOT).contains(USER_TAKEN_CONSTRAINT);
    }
}
