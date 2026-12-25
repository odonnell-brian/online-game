package com.brian.onlinegame.config;

import com.brian.onlinegame.core.tictactoe.TicTacToeRules;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Registers the game rules as beans, so the classes in {@code core} need no Spring annotations. */
@Configuration
public class GameConfig {

    @Bean
    public TicTacToeRules ticTacToeRules() {
        return new TicTacToeRules();
    }
}
