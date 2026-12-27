package com.brian.onlinegame.controller;

import com.brian.onlinegame.model.LoginRequest;
import com.brian.onlinegame.model.RegisterRequest;
import com.brian.onlinegame.model.UserResponse;
import com.brian.onlinegame.security.LoggedInUser;
import com.brian.onlinegame.security.SessionLogin;
import com.brian.onlinegame.service.RegistrationService;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Accounts and sessions. Logout is not here: Spring Security handles it, as set up in {@code SecurityConfig}. */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final RegistrationService registration;
    private final SessionLogin sessionLogin;

    public AuthController(RegistrationService registration, SessionLogin sessionLogin) {
        this.registration = registration;
        this.sessionLogin = sessionLogin;
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public UserResponse register(@Valid @RequestBody RegisterRequest request) {
        return UserResponse.from(registration.register(request.username(), request.password()));
    }

    @PostMapping("/login")
    public UserResponse login(@Valid @RequestBody LoginRequest login, HttpServletRequest request, HttpServletResponse response) {
        return UserResponse.from(sessionLogin.login(login.username(), login.password(), request, response));
    }

    /** The current user. {@code SecurityConfig} already answers 401 when nobody is logged in. */
    @GetMapping("/me")
    public UserResponse me(@AuthenticationPrincipal LoggedInUser user) {
        return UserResponse.from(user);
    }
}
