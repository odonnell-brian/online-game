package com.brian.onlinegame.security;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.brian.onlinegame.service.RegistrationService;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

/** The throttle as part of a real login, with a limit of 2. Counts last for the whole class, so each test uses its own names. */
@SpringBootTest(
        properties = {"spring.datasource.url=jdbc:h2:mem:throttling;DB_CLOSE_DELAY=-1", "app.login-throttle.max-attempts=2"})
@AutoConfigureMockMvc
class LoginThrottlingTest {

    private static final String PASSWORD = "correct-horse";
    private static final String ADDRESS = "192.0.2.1";

    @Autowired private MockMvc mvc;
    @Autowired private RegistrationService registration;

    @Test
    void afterTooManyWrongPasswordsEvenTheRightOneIsRefused() throws Exception {
        registration.register("Guessed", PASSWORD);
        failTwice("Guessed");

        login("Guessed", PASSWORD, ADDRESS).andExpect(status().isTooManyRequests()).andExpect(header().exists("Retry-After"));
    }

    /** Otherwise a 429 would reveal which names exist. */
    @Test
    void unknownNamesAreRefusedInTheSameWay() throws Exception {
        failTwice("nobody");

        login("nobody", PASSWORD, ADDRESS).andExpect(status().isTooManyRequests()).andExpect(header().exists("Retry-After"));
    }

    @Test
    void aSuccessfulLoginResetsTheCount() throws Exception {
        registration.register("Forgetful", PASSWORD);

        for (int i = 0; i < 3; i++) {
            login("Forgetful", "wrong-password", ADDRESS).andExpect(status().isUnauthorized());
            login("Forgetful", PASSWORD, ADDRESS).andExpect(status().isOk());
        }
    }

    @Test
    void nobodyCanBeLockedOutFromAnotherAddress() throws Exception {
        registration.register("Targeted", PASSWORD);
        failTwice("Targeted");

        login("Targeted", PASSWORD, "192.0.2.2").andExpect(status().isOk());
    }

    // Helpers

    private void failTwice(String username) throws Exception {
        login(username, "wrong-password", ADDRESS).andExpect(status().isUnauthorized());
        login(username, "wrong-password", ADDRESS).andExpect(status().isUnauthorized());
    }

    private ResultActions login(String username, String password, String address) throws Exception {
        return mvc.perform(
                post("/api/auth/login")
                        .remoteAddress(address)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"%s\",\"password\":\"%s\"}".formatted(username, password)));
    }
}
