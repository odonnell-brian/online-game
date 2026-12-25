package com.brian.onlinegame.core.tictactoe;

import com.brian.onlinegame.core.GameRules;
import com.brian.onlinegame.core.model.GameOutcome;
import com.brian.onlinegame.core.model.MoveResult;
import com.brian.onlinegame.core.model.Seat;

/** The rules of tic-tac-toe. Not finished: only the player counts are implemented. */
public class TicTacToeRules implements GameRules<TicTacToeState, TicTacToeMove> {

    private static final int MIN_PLAYERS = 2;
    private static final int MAX_PLAYERS = 2;

    @Override
    public int minPlayers() {
        return MIN_PLAYERS;
    }

    @Override
    public int maxPlayers() {
        return MAX_PLAYERS;
    }

    @Override
    public TicTacToeState initialState() {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    @Override
    public MoveResult<TicTacToeState> apply(TicTacToeState state, TicTacToeMove move, Seat seat) {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    @Override
    public GameOutcome outcome(TicTacToeState state) {
        throw new UnsupportedOperationException("Not implemented yet");
    }
}
