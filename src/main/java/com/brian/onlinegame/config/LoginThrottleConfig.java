package com.brian.onlinegame.config;

import com.brian.onlinegame.security.LoginThrottleProperties;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

/** What the login throttle needs. The clock is a bean so that tests can move time forward instead of waiting. */
@Configuration
@EnableConfigurationProperties(LoginThrottleProperties.class)
public class LoginThrottleConfig {

    @Bean
    public Clock clock() {
        return Clock.systemUTC();
    }
}
