package com.brian.onlinegame.core.tictactoe;

import com.brian.onlinegame.core.GameRules;
import com.brian.onlinegame.core.model.GameOutcome;
import com.brian.onlinegame.core.model.MoveResult;
import com.brian.onlinegame.core.model.Seat;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/** The rules of tic-tac-toe. Seat 0 moves first. Not finished: {@link #apply} still throws. */
public class TicTacToeRules implements GameRules<TicTacToeState, TicTacToeMove> {

    private static final int MIN_PLAYERS = 2;
    private static final int MAX_PLAYERS = 2;

    /** The squares of each row, then each column, then each diagonal. */
    private static final List<int[]> WINNING_LINES =
            List.of(
                    new int[] {0, 1, 2},
                    new int[] {3, 4, 5},
                    new int[] {6, 7, 8},
                    new int[] {0, 3, 6},
                    new int[] {1, 4, 7},
                    new int[] {2, 5, 8},
                    new int[] {0, 4, 8},
                    new int[] {2, 4, 6});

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
        return new TicTacToeState(
                Collections.nCopies(TicTacToeState.NUM_CELLS, new Cell.Empty()), new Seat(0));
    }

    @Override
    public MoveResult<TicTacToeState> apply(TicTacToeState state, TicTacToeMove move, Seat seat) {
        // TODO(human): reject illegal moves, then return the state after a legal one
        throw new UnsupportedOperationException("Not implemented yet");
    }

    /**
     * {@inheritDoc}
     *
     * <p>The winner is read from the board, not from {@code toMove}: the turn has already passed by
     * the time a winning move is evaluated.
     */
    @Override
    public GameOutcome outcome(TicTacToeState state) {
        for (int[] line : WINNING_LINES) {
            Cell first = state.cells().get(line[0]);

            if (first instanceof Cell.Marked(Seat seat)
                    && Arrays.stream(line).allMatch(i -> state.cells().get(i).equals(first))) {
                return new GameOutcome.Win(seat, TicTacToeOutcome.THREE_IN_A_ROW);
            }
        }

        return state.cells().contains(new Cell.Empty())
                ? new GameOutcome.InProgress()
                : new GameOutcome.Draw(TicTacToeOutcome.BOARD_FULL);
    }
}
