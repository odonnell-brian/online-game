package com.brian.onlinegame.security;

import static org.assertj.core.api.Assertions.assertThat;

import com.brian.onlinegame.service.RegistrationService;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

/** Runs a real server, because it is Tomcat that writes the session cookie. MockMvc never creates one. */
@SpringBootTest(
        webEnvironment = WebEnvironment.RANDOM_PORT,
        properties = "spring.datasource.url=jdbc:h2:mem:cookie;DB_CLOSE_DELAY=-1")
class SessionCookieTest {

    @LocalServerPort private int port;
    @Autowired private RegistrationService registration;

    @Test
    void theSessionCookieIsHiddenFromScriptsAndOtherSites() throws Exception {
        registration.register("Brian", "correct-horse");
        HttpRequest login =
                HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/api/auth/login"))
                        .header(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                        .POST(HttpRequest.BodyPublishers.ofString("{\"username\":\"Brian\",\"password\":\"correct-horse\"}"))
                        .build();

        try (HttpClient client = HttpClient.newHttpClient()) {
            HttpResponse<String> response = client.send(login, HttpResponse.BodyHandlers.ofString());

            assertThat(response.statusCode()).isEqualTo(200);
            assertThat(response.headers().firstValue(HttpHeaders.SET_COOKIE).orElseThrow())
                    .startsWith("JSESSIONID=")
                    .contains("HttpOnly")
                    .contains("SameSite=Lax");
        }
    }
}
