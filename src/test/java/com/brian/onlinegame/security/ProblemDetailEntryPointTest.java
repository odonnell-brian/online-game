package com.brian.onlinegame.security;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.BadCredentialsException;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

class ProblemDetailEntryPointTest {

    private final JsonMapper jsonMapper = JsonMapper.builder().build();

    @Test
    void writesA401ProblemWithoutTheInternalReason() throws Exception {
        MockHttpServletResponse response = new MockHttpServletResponse();

        new ProblemDetailEntryPoint(jsonMapper)
                .commence(new MockHttpServletRequest(), response, new BadCredentialsException("internal reason"));

        assertThat(response.getStatus()).isEqualTo(401);
        assertThat(MediaType.parseMediaType(response.getContentType()).isCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON)).isTrue();
        assertThat(response.getContentAsString()).doesNotContain("internal reason");

        JsonNode body = jsonMapper.readTree(response.getContentAsString());
        assertThat(body.get("status").asInt()).isEqualTo(401);
        assertThat(body.get("title").asString()).isEqualTo("Unauthorized");
        assertThat(body.get("detail").asString()).isEqualTo("You need to log in first.");
    }
}
