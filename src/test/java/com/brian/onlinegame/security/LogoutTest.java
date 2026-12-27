package com.brian.onlinegame.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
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

/** Logging out through the real filter chain. Every test starts logged in, unless it uses no session. */
@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:logout;DB_CLOSE_DELAY=-1")
@AutoConfigureMockMvc
class LogoutTest {

    @Autowired private MockMvc mvc;
    @Autowired private UserRepository users;
    @Autowired private RegistrationService registration;

    private final MockHttpSession session = new MockHttpSession();

    @BeforeEach
    void logIn() throws Exception {
        if (users.findByUsernameNormalized(Usernames.normalize("Brian")).isEmpty()) {
            registration.register("Brian", "correct-horse");
        }
        mvc.perform(
                        post("/api/auth/login")
                                .session(session)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"username\":\"Brian\",\"password\":\"correct-horse\"}"))
                .andExpect(status().isOk());
    }

    /** Deleting the browser's cookie is not enough, because anyone with a copy of it would still be logged in. */
    @Test
    void theOldSessionStopsWorking() throws Exception {
        mvc.perform(post("/api/auth/logout").session(session)).andExpect(status().isNoContent()).andExpect(content().string(""));

        assertThat(session.isInvalid()).isTrue();
        mvc.perform(get("/api/auth/me").session(session)).andExpect(status().isUnauthorized());
    }

    @Test
    void loggingOutWithoutALoginAlsoReturns204() throws Exception {
        mvc.perform(post("/api/auth/logout")).andExpect(status().isNoContent());
    }

    /** A link or image on another site can send a GET, so it must not log anyone out. */
    @Test
    void getDoesNotLogOut() throws Exception {
        mvc.perform(get("/api/auth/logout").session(session));

        mvc.perform(get("/api/auth/me").session(session)).andExpect(status().isOk());
    }
}
