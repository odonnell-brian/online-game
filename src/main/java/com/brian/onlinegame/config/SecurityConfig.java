package com.brian.onlinegame.config;

import com.brian.onlinegame.security.ProblemDetailEntryPoint;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;

import tools.jackson.databind.json.JsonMapper;

/**
 * Decides which requests need a login, and how passwords are hashed.
 *
 * <p>Every request needs a login unless its path is listed as public, so a new endpoint starts out locked.
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http, AuthenticationEntryPoint entryPoint) {
        http.authorizeHttpRequests(auth ->
                        auth.requestMatchers("/api/local/**", "/api/auth/register", "/api/auth/login")
                                .permitAll()
                                .anyRequest()
                                .authenticated())
                // CSRF protection is off until Phase 3, where it is attacked and then fixed. Until then, only run the app locally.
                .csrf(AbstractHttpConfigurer::disable)
                .exceptionHandling(exceptions -> exceptions.authenticationEntryPoint(entryPoint));
        return http.build();
    }

    @Bean
    public AuthenticationEntryPoint authenticationEntryPoint(JsonMapper jsonMapper) {
        return new ProblemDetailEntryPoint(jsonMapper);
    }

    /** Stores the algorithm with each hash, such as {@code {bcrypt}...}, so it can change later without breaking existing passwords. */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return PasswordEncoderFactories.createDelegatingPasswordEncoder();
    }
}
