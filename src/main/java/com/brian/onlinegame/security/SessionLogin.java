package com.brian.onlinegame.security;

import com.brian.onlinegame.exception.TooManyLoginAttemptsException;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.stereotype.Component;

/**
 * Logs someone in and remembers it in their session.
 *
 * <p>Spring's own login filter would change the session ID and save the login itself. A login in our own endpoint has to do both.
 */
@Component
public class SessionLogin {

    private final AuthenticationManager authenticationManager;
    private final SecurityContextRepository securityContextRepository;
    private final LoginThrottle throttle;

    public SessionLogin(
            AuthenticationManager authenticationManager, SecurityContextRepository securityContextRepository, LoginThrottle throttle) {
        this.authenticationManager = authenticationManager;
        this.securityContextRepository = securityContextRepository;
        this.throttle = throttle;
    }

    /**
     * Checks the password, and makes later requests with the same session count as this user.
     *
     * @throws AuthenticationException if the username or password is wrong
     * @throws TooManyLoginAttemptsException if there were too many attempts, even if the password is right
     */
    public LoggedInUser login(String username, String password, HttpServletRequest request, HttpServletResponse response) {
        throttle.registerAttempt(username, request.getRemoteAddr());
        Authentication auth = authenticationManager.authenticate(UsernamePasswordAuthenticationToken.unauthenticated(username, password));

        request.getSession();
        request.changeSessionId();
        SecurityContext securityContext = SecurityContextHolder.createEmptyContext();
        securityContext.setAuthentication(auth);
        securityContextRepository.saveContext(securityContext, request, response);

        throttle.reset(username, request.getRemoteAddr());
        return (LoggedInUser) auth.getPrincipal();
    }
}
