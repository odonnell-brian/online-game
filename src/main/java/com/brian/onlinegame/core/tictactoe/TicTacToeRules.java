package com.brian.onlinegame.core.tictactoe;

import com.brian.onlinegame.core.GameRules;
import com.brian.onlinegame.core.model.GameOutcome;
import com.brian.onlinegame.core.model.MoveResult;
import com.brian.onlinegame.core.model.RejectionReason;
import com.brian.onlinegame.core.model.Seat;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/** The rules of tic-tac-toe. Seat 0 moves first. */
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
        return new TicTacToeState(Collections.nCopies(TicTacToeState.NUM_CELLS, new Cell.Empty()), new Seat(0));
    }

    @Override
    public MoveResult<TicTacToeState> apply(TicTacToeState state, TicTacToeMove move, Seat seat) {
        if (outcome(state).isFinished()) {
            return new MoveResult.Rejected<>(RejectionReason.CommonRejection.GAME_OVER);
        }

        if (seat.index() >= maxPlayers()) {
            return new MoveResult.Rejected<>(RejectionReason.CommonRejection.INVALID_SEAT);
        }

        if (move.square() < 0 || move.square() >= TicTacToeState.NUM_CELLS) {
            return new MoveResult.Rejected<>(TicTacToeRejection.OUT_OF_BOUNDS);
        }

        if (!seat.equals(state.toMove())) {
            return new MoveResult.Rejected<>(RejectionReason.CommonRejection.NOT_YOUR_TURN);
        }

        if (state.cells().get(move.square()) instanceof Cell.Marked) {
            return new MoveResult.Rejected<>(TicTacToeRejection.SQUARE_OCCUPIED);
        }

        List<Cell> updatedBoard = new ArrayList<>(state.cells());
        updatedBoard.set(move.square(), new Cell.Marked(seat));
        Seat newSeat = new Seat((seat.index() + 1) % maxPlayers());
        TicTacToeState newState = new TicTacToeState(updatedBoard, newSeat);
        return new MoveResult.Ok<>(newState);
    }

    /**
     * {@inheritDoc}
     *
     * <p>The winner is read from the board, not from {@code toMove}: the turn has already passed by the time a winning move is evaluated.
     */
    @Override
    public GameOutcome outcome(TicTacToeState state) {
        for (int[] line : WINNING_LINES) {
            Cell first = state.cells().get(line[0]);

            if (first instanceof Cell.Marked(Seat seat) && Arrays.stream(line).allMatch(i -> state.cells().get(i).equals(first))) {
                return new GameOutcome.Win(seat, TicTacToeOutcome.THREE_IN_A_ROW);
            }
        }

        return state.cells().contains(new Cell.Empty()) ? new GameOutcome.InProgress() : new GameOutcome.Draw(TicTacToeOutcome.BOARD_FULL);
    }
}
