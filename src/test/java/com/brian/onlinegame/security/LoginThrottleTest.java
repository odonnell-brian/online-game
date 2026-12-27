package com.brian.onlinegame.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

import com.brian.onlinegame.exception.TooManyLoginAttemptsException;

import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

/** Plain unit tests with a clock that only moves when a test moves it. */
class LoginThrottleTest {

    private static final int MAX_ATTEMPTS = 3;
    private static final int MAX_ENTRIES = 50; // Far from MAX_ATTEMPTS, so that mixing the two up fails a test.
    private static final Duration WINDOW = Duration.ofMinutes(5);
    private static final String ADDRESS = "192.0.2.1";

    private final MovableClock clock = new MovableClock();
    private final LoginThrottle throttle = new LoginThrottle(new LoginThrottleProperties(MAX_ATTEMPTS, WINDOW, MAX_ENTRIES), clock);

    @Test
    void limitExpiresAfterWindow() {
        useAllAttempts("brian", ADDRESS);
        assertRefused("brian", ADDRESS);
        clock.advance(WINDOW);

        useAllAttempts("brian", ADDRESS);
    }

    @Test
    void theWaitIsWhatIsLeftOfTheWindow() {
        useAllAttempts("brian", ADDRESS);
        clock.advance(Duration.ofMinutes(1));

        assertThatExceptionOfType(TooManyLoginAttemptsException.class)
                .isThrownBy(() -> throttle.registerAttempt("brian", ADDRESS))
                .satisfies(ex -> assertThat(ex.getRetryAfter()).isEqualTo(WINDOW.minusMinutes(1)));
    }

    @Test
    void resetStartsTheCountAgain() {
        useAllAttempts("brian", ADDRESS);

        throttle.reset("brian", ADDRESS);

        useAllAttempts("brian", ADDRESS);
        assertRefused("brian", ADDRESS);
    }

    @Test
    void changingTheCaseOfTheNameDoesNotGiveMoreAttempts() {
        useAllAttempts("brian", ADDRESS);

        assertRefused("BRIAN", ADDRESS);
    }

    @Test
    void otherNamesAndAddressesAreCountedSeparately() {
        useAllAttempts("brian", ADDRESS);

        assertAllowed("someone_else", ADDRESS);
        assertAllowed("brian", "192.0.2.2");
    }

    @Test
    void madeUpNamesCannotFillTheMemory() {
        for (int i = 0; i < 10 * MAX_ENTRIES; i++) {
            assertAllowed("made_up_" + i, ADDRESS);
        }

        assertThat(throttle.trackedCount()).isBetween(1, MAX_ENTRIES);
    }

    @Test
    void simultaneousAttemptsCannotPassTheLimit() throws Exception {
        List<Callable<Boolean>> attempts = new ArrayList<>();
        for (int i = 0; i < 2000; i++) {
            attempts.add(() -> isAllowed("brian", ADDRESS));
        }

        int allowed = 0;
        try (ExecutorService threads = Executors.newFixedThreadPool(8)) {
            for (Future<Boolean> result : threads.invokeAll(attempts)) {
                allowed += result.get() ? 1 : 0;
            }
        }

        assertThat(allowed).isEqualTo(MAX_ATTEMPTS);
    }

    // Helpers

    private void useAllAttempts(String username, String address) {
        for (int i = 0; i < MAX_ATTEMPTS; i++) {
            assertAllowed(username, address);
        }
    }

    private void assertAllowed(String username, String address) {
        assertThatCode(() -> throttle.registerAttempt(username, address)).doesNotThrowAnyException();
    }

    private void assertRefused(String username, String address) {
        assertThatExceptionOfType(TooManyLoginAttemptsException.class).isThrownBy(() -> throttle.registerAttempt(username, address));
    }

    private boolean isAllowed(String username, String address) {
        try {
            throttle.registerAttempt(username, address);
            return true;
        } catch (TooManyLoginAttemptsException ex) {
            return false;
        }
    }

    private static class MovableClock extends Clock {

        private Instant now = Instant.parse("2026-01-01T00:00:00Z");

        void advance(Duration duration) {
            now = now.plus(duration);
        }

        @Override
        public Instant instant() {
            return now;
        }

        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }
    }
}
