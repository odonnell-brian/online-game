package com.brian.onlinegame.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.brian.onlinegame.entity.User;
import com.brian.onlinegame.exception.UsernameTakenException;
import com.brian.onlinegame.repository.UserRepository;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

/**
 * Registration against a real, in-memory database.
 *
 * <p>Not {@code @Transactional}: a test transaction would wrap the service's own, and hide when the database reports a taken name. Saved
 * users therefore stay for the whole class, so each test uses its own names.
 */
@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:registration;DB_CLOSE_DELAY=-1")
class RegistrationServiceTest {

    private static final String PASSWORD = "correct-horse";

    @Autowired private RegistrationService registration;
    @Autowired private UserRepository users;
    @Autowired private PasswordEncoder passwordEncoder;

    @Test
    void storesAHashThatMatchesThePassword() {
        User registered = registration.register("Hashed", PASSWORD);

        User stored = users.findById(registered.getId()).orElseThrow();
        assertThat(stored.getUsername()).isEqualTo("Hashed");
        assertThat(stored.getPasswordHash()).startsWith("{bcrypt}").doesNotContain(PASSWORD);
        assertThat(passwordEncoder.matches(PASSWORD, stored.getPasswordHash())).isTrue();
    }

    @Test
    void samePasswordGetsDifferentHashes() {
        User first = registration.register("Salted1", PASSWORD);
        User second = registration.register("Salted2", PASSWORD);

        assertThat(first.getPasswordHash()).isNotEqualTo(second.getPasswordHash());
    }

    @Test
    void rejectsAUsernameThatDiffersOnlyByCase() {
        registration.register("Brian", PASSWORD);

        assertThatThrownBy(() -> registration.register("brian", PASSWORD)).isInstanceOf(UsernameTakenException.class);
    }

    @Test
    void simultaneousSignupsForOneNameCreateOneAccount() throws Exception {
        int signups = 4;
        CountDownLatch start = new CountDownLatch(1);
        Callable<User> signup =
                () -> {
                    start.await();
                    return registration.register("Racer", PASSWORD);
                };

        int created = 0;
        List<Throwable> failures = new ArrayList<>();
        try (ExecutorService threads = Executors.newFixedThreadPool(signups)) {
            List<Future<User>> results = new ArrayList<>();
            for (int i = 0; i < signups; i++) {
                results.add(threads.submit(signup));
            }
            start.countDown();

            for (Future<User> result : results) {
                try {
                    result.get();
                    created++;
                } catch (ExecutionException ex) {
                    failures.add(ex.getCause());
                }
            }
        }

        assertThat(created).isEqualTo(1);
        assertThat(failures).hasSize(signups - 1).allSatisfy(ex -> assertThat(ex).isInstanceOf(UsernameTakenException.class));
    }
}
