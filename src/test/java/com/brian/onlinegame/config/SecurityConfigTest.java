package com.brian.onlinegame.config;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.brian.onlinegame.controller.LocalGameController;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

/** Which paths need a login. {@code LocalGameControllerTest} already covers the public local game. */
@WebMvcTest(LocalGameController.class)
@Import({GameConfig.class, SecurityConfig.class})
class SecurityConfigTest {

    @Autowired private MockMvc mvc;

    /** The path has no controller, so a 401 can only come from the default rule. Without that rule it would be a 404. */
    @Test
    void unlistedPathWithoutALoginReturns401() throws Exception {
        mvc.perform(get("/api/does-not-exist"))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.detail").value("You need to log in first."));
    }
}
