package com.brian.onlinegame.security;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;

/**
 * Limits on repeated logins, from the {@code app.login-throttle} settings.
 *
 * @param maxAttempts how many attempts are allowed before the next one is refused
 * @param window how long until the count starts again
 * @param maxEntries how many username and address pairs to remember, so that made-up names cannot fill the memory
 */
@Validated
@ConfigurationProperties("app.login-throttle")
public record LoginThrottleProperties(@Positive int maxAttempts, @NotNull Duration window, @Positive int maxEntries) {}
