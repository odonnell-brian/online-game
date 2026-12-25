package com.brian.onlinegame.controller;

import com.brian.onlinegame.core.model.MoveResult;
import com.brian.onlinegame.core.model.RejectionReason;
import com.brian.onlinegame.core.model.Seat;
import com.brian.onlinegame.core.tictactoe.TicTacToeRules;
import com.brian.onlinegame.core.tictactoe.TicTacToeState;
import com.brian.onlinegame.exception.MoveRejectedException;
import com.brian.onlinegame.model.LocalGameResponse;
import com.brian.onlinegame.model.LocalMoveRequest;

import jakarta.validation.Valid;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * A two-player game on one screen. Nothing is stored: the browser sends the whole state with every move, so the server has to trust it.
 * Online games will keep their state on the server instead.
 */
@RestController
@RequestMapping("/api/local")
public class LocalGameController {

    private final TicTacToeRules rules;

    public LocalGameController(TicTacToeRules rules) {
        this.rules = rules;
    }

    @GetMapping("/new")
    public LocalGameResponse newGame() {
        return toResponse(rules.initialState());
    }

    @PostMapping("/move")
    public LocalGameResponse move(@Valid @RequestBody LocalMoveRequest request) {
        MoveResult<TicTacToeState> result = rules.apply(request.toState(), request.move(), new Seat(request.toMove()));

        return switch (result) {
            case MoveResult.Ok(TicTacToeState state) -> toResponse(state);
            case MoveResult.Rejected(RejectionReason reason) -> throw new MoveRejectedException(reason);
        };
    }

    private LocalGameResponse toResponse(TicTacToeState state) {
        return LocalGameResponse.from(state, rules.outcome(state));
    }
}
