package com.brian.onlinegame.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.brian.onlinegame.entity.User;
import com.brian.onlinegame.repository.UserRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;

@DataJpaTest
@Import(AccountUserDetailsService.class)
class AccountUserDetailsServiceTest {

    private static final String PASSWORD = "correct-horse";

    private final PasswordEncoder passwordEncoder = PasswordEncoderFactories.createDelegatingPasswordEncoder();

    @Autowired private UserRepository users;
    @Autowired private AccountUserDetailsService service;

    private User brian;

    @BeforeEach
    void saveAUser() {
        brian = users.saveAndFlush(new User("Brian", passwordEncoder.encode(PASSWORD)));
    }

    @Test
    void findsAUserWhateverTheCase() {
        UserDetails found = service.loadUserByUsername("BRIAN");

        assertThat(found.getUsername()).isEqualTo("Brian");
        assertThat(found.getPassword()).isEqualTo(brian.getPasswordHash());
    }

    @Test
    void unknownUserIsNotFound() {
        assertThatThrownBy(() -> service.loadUserByUsername("nobody")).isInstanceOf(UsernameNotFoundException.class);
    }

    /** The logged-in user is what ends up in the session. */
    @Test
    void theHashIsGoneAfterLoggingIn() {
        DaoAuthenticationProvider provider = new DaoAuthenticationProvider(service);
        provider.setPasswordEncoder(passwordEncoder);

        Authentication login =
                new ProviderManager(provider).authenticate(UsernamePasswordAuthenticationToken.unauthenticated("brian", PASSWORD));

        assertThat(login.getPrincipal()).isInstanceOfSatisfying(UserDetails.class, user -> assertThat(user.getPassword()).isNull());
    }
}
