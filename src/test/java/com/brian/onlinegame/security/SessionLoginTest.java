package com.brian.onlinegame.security;

import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.brian.onlinegame.exception.TooManyLoginAttemptsException;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;

import java.time.Clock;
import java.time.Duration;

class SessionLoginTest {

    private final AuthenticationManager authenticationManager = mock(AuthenticationManager.class);
    private final LoginThrottle throttle = new LoginThrottle(new LoginThrottleProperties(1, Duration.ofMinutes(5), 10), Clock.systemUTC());
    private final SessionLogin sessionLogin =
            new SessionLogin(authenticationManager, new HttpSessionSecurityContextRepository(), throttle);

    /** Checking a password is slow on purpose, so a refused attempt must not cost the server that work. */
    @Test
    void aRefusedAttemptNeverChecksThePassword() {
        when(authenticationManager.authenticate(any())).thenThrow(new BadCredentialsException("wrong"));
        assertThatExceptionOfType(BadCredentialsException.class).isThrownBy(this::login);

        assertThatExceptionOfType(TooManyLoginAttemptsException.class).isThrownBy(this::login);

        verify(authenticationManager, times(1)).authenticate(any());
    }

    private void login() {
        sessionLogin.login("brian", "wrong-password", new MockHttpServletRequest(), new MockHttpServletResponse());
    }
}
