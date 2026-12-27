package com.brian.onlinegame.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.brian.onlinegame.entity.Usernames;
import com.brian.onlinegame.repository.UserRepository;
import com.brian.onlinegame.service.RegistrationService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

/** Logging in through the real filter chain, against an in-memory database. */
@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:login;DB_CLOSE_DELAY=-1")
@AutoConfigureMockMvc
class LoginTest {

    private static final String PASSWORD = "correct-horse";

    @Autowired private MockMvc mvc;
    @Autowired private UserRepository users;
    @Autowired private RegistrationService registration;

    private final MockHttpSession session = new MockHttpSession();

    @BeforeEach
    void registerBrianOnce() {
        if (users.findByUsernameNormalized(Usernames.normalize("Brian")).isEmpty()) {
            registration.register("Brian", PASSWORD);
        }
    }

    @Test
    void loginIgnoresCaseAndReturnsTheUser() throws Exception {
        login("BRIAN", PASSWORD).andExpect(status().isOk()).andExpect(jsonPath("$.username").value("Brian"));
    }

    @Test
    void loginWorksWithoutAnExistingSession() throws Exception {
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content(json("Brian", PASSWORD)))
                .andExpect(status().isOk());
    }

    @Test
    void loggedInSessionPersistsAcrossCalls() throws Exception {
        login("Brian", PASSWORD).andExpect(status().isOk());
        mvc.perform(get("/api/auth/me").session(session)).andExpect(status().isOk()).andExpect(jsonPath("$.username").value("Brian"));
    }

    /** Otherwise an attacker who planted a session ID before the login could use it afterwards. */
    @Test
    void loginChangesTheSessionId() throws Exception {
        String before = session.getId();

        login("Brian", PASSWORD).andExpect(status().isOk());

        assertThat(session.getId()).isNotEqualTo(before);
    }

    @Test
    void wrongPasswordAndUnknownUserGetTheSameResponse() throws Exception {
        String wrongPassword = failedLogin("Brian", "wrong-password");
        String unknownUser = failedLogin("nobody", PASSWORD);

        assertThat(wrongPassword).isEqualTo(unknownUser);
    }

    @Test
    void meNeedsALogin() throws Exception {
        mvc.perform(get("/api/auth/me")).andExpect(status().isUnauthorized());
    }

    // Helpers

    private ResultActions login(String username, String password) throws Exception {
        return mvc.perform(
                post("/api/auth/login").session(session).contentType(MediaType.APPLICATION_JSON).content(json(username, password)));
    }

    private String failedLogin(String username, String password) throws Exception {
        return login(username, password)
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andReturn()
                .getResponse()
                .getContentAsString();
    }

    private static String json(String username, String password) {
        return "{\"username\":\"%s\",\"password\":\"%s\"}".formatted(username, password);
    }
}
