package com.brian.onlinegame.repository;

import com.brian.onlinegame.entity.User;
import com.brian.onlinegame.entity.Usernames;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserRepository extends JpaRepository<User, UUID> {

    /** Expects a name that has been through {@link Usernames#normalize}. */
    Optional<User> findByUsernameNormalized(String usernameNormalized);
}
