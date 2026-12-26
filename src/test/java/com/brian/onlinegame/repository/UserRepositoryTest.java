package com.brian.onlinegame.repository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.brian.onlinegame.entity.User;
import com.brian.onlinegame.entity.Usernames;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.dao.DataIntegrityViolationException;

/** Runs the real migrations against an in-memory database, and checks that the entity matches them. */
@DataJpaTest
class UserRepositoryTest {

    @Autowired private UserRepository users;
    @Autowired private TestEntityManager entityManager;

    @Test
    void findsASavedUserWhateverTheCase() {
        User saved = users.saveAndFlush(new User("Brian", "hash"));
        entityManager.clear(); // Otherwise the lookup returns the same object without reading the row.

        User found = users.findByUsernameNormalized(Usernames.normalize("BRIAN")).orElseThrow();

        assertThat(found).isNotSameAs(saved);
        assertThat(found.getId()).isNotNull().isEqualTo(saved.getId());
        assertThat(found.getUsername()).isEqualTo("Brian");
        assertThat(found.getPasswordHash()).isEqualTo("hash");
    }

    @Test
    void rejectsAUsernameThatDiffersOnlyByCase() {
        users.saveAndFlush(new User("Brian", "hash"));

        assertThatThrownBy(() -> users.saveAndFlush(new User("brian", "hash")))
                .isInstanceOf(DataIntegrityViolationException.class)
                .message()
                .containsIgnoringCase("uq_username");
    }
}
