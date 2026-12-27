package com.brian.onlinegame.controller;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.brian.onlinegame.config.SecurityConfig;
import com.brian.onlinegame.entity.User;
import com.brian.onlinegame.exception.TooManyLoginAttemptsException;
import com.brian.onlinegame.exception.UsernameTakenException;
import com.brian.onlinegame.security.SessionLogin;
import com.brian.onlinegame.service.RegistrationService;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.time.Duration;

/** The HTTP side of accounts: validation, status codes and response bodies. The service is a fake. */
@WebMvcTest(AuthController.class)
@Import(SecurityConfig.class)
class AuthControllerTest {

    private static final String PASSWORD = "correct-horse";

    @Autowired private MockMvc mvc;
    @MockitoBean private RegistrationService registration;
    @MockitoBean private SessionLogin sessionLogin;

    @Test
    void register_returns201WithoutThePasswordOrHash() throws Exception {
        when(registration.register("Brian", PASSWORD)).thenReturn(new User("Brian", "stored-hash"));

        register("Brian", PASSWORD)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.username").value("Brian"))
                .andExpect(content().string(not(containsString(PASSWORD))))
                .andExpect(content().string(not(containsString("stored-hash"))));
    }

    @Test
    void register_takenNameReturns409() throws Exception {
        when(registration.register(any(), any())).thenThrow(new UsernameTakenException());

        register("Brian", PASSWORD)
                .andExpect(status().isConflict())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.title").value("Username taken"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "ab", "a23456789012345678901", "has space", "dash-ed", "brıan", "<script>"})
    void register_invalidUsernameReturns400(String username) throws Exception {
        expectInvalid(register(username, PASSWORD), "username");
    }

    @Test
    void register_shortPasswordReturns400WithoutRepeatingIt() throws Exception {
        expectInvalid(register("Brian", "7-chars"), "password").andExpect(content().string(not(containsString("7-chars"))));
    }

    @Test
    void register_passwordOver72BytesReturns400() throws Exception {
        expectInvalid(register("Brian", "a".repeat(73)), "password");
        expectInvalid(register("Brian", "é".repeat(37)), "password"); // 37 characters, but 74 bytes
    }

    @Test
    void register_passwordOfExactly72BytesIsAccepted() throws Exception {
        String password = "é".repeat(36);
        when(registration.register("Brian", password)).thenReturn(new User("Brian", "stored-hash"));

        register("Brian", password).andExpect(status().isCreated());
    }

    @Test
    void register_missingFieldsReturn400() throws Exception {
        registerJson("{}").andExpect(status().isBadRequest()).andExpect(jsonPath("$.errors.length()").value(2));
    }

    @Test
    void login_tooManyAttemptsReturns429WithTheWait() throws Exception {
        when(sessionLogin.login(any(), any(), any(), any())).thenThrow(new TooManyLoginAttemptsException(Duration.ofMillis(1500)));

        login("Brian", PASSWORD)
                .andExpect(status().isTooManyRequests())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(header().string("Retry-After", "2"));
    }

    @Test
    void login_usernameTooLongToExistReturns400() throws Exception {
        login("a".repeat(21), PASSWORD).andExpect(status().isBadRequest()).andExpect(jsonPath("$.errors[0].field").value("username"));
        verifyNoInteractions(sessionLogin);
    }

    // Helpers

    private ResultActions expectInvalid(ResultActions result, String field) throws Exception {
        verifyNoInteractions(registration);
        return result.andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.length()").value(1))
                .andExpect(jsonPath("$.errors[0].field").value(field));
    }

    private ResultActions register(String username, String password) throws Exception {
        return registerJson("{\"username\":\"%s\",\"password\":\"%s\"}".formatted(username, password));
    }

    private ResultActions registerJson(String json) throws Exception {
        return mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content(json));
    }

    private ResultActions login(String username, String password) throws Exception {
        String json = "{\"username\":\"%s\",\"password\":\"%s\"}".formatted(username, password);
        return mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content(json));
    }
}
