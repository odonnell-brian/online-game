package com.brian.onlinegame.core.tictactoe;

import static org.assertj.core.api.Assertions.assertThat;

import com.brian.onlinegame.core.model.GameOutcome;
import com.brian.onlinegame.core.model.MoveResult;
import com.brian.onlinegame.core.model.RejectionReason;
import com.brian.onlinegame.core.model.RejectionReason.CommonRejection;
import com.brian.onlinegame.core.model.Seat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.stream.Stream;

/**
 * Boards are written as 9 characters, row by row: {@code 0} and {@code 1} are squares marked by
 * that seat, and {@code .} is an empty square.
 */
class TicTacToeRulesTest {

    private static final Seat SEAT_0 = new Seat(0);
    private static final Seat SEAT_1 = new Seat(1);
    private static final Seat SEAT_NOT_IN_GAME = new Seat(2);

    private static final String EMPTY = "..." + "..." + "...";
    private static final String WON_BY_SEAT_0 = "000" + "11." + "...";
    private static final String DRAWN = "010" + "011" + "100";

    private final TicTacToeRules rules = new TicTacToeRules();

    // Setup

    @Test
    void needsExactlyTwoPlayers() {
        assertThat(rules.minPlayers()).isEqualTo(2);
        assertThat(rules.maxPlayers()).isEqualTo(2);
    }

    @Test
    void startsWithAnEmptyBoardAndSeat0ToMove() {
        assertThat(rules.initialState()).isEqualTo(state(EMPTY, SEAT_0));
    }

    // Outcome

    @ParameterizedTest
    @ValueSource(strings = {EMPTY, "0.." + ".1." + "...", "010" + "101" + "10."})
    void isInProgressWhileThereIsNoLineAndRoomToMove(String board) {
        assertThat(rules.outcome(state(board, SEAT_0))).isEqualTo(new GameOutcome.InProgress());
    }

    @ParameterizedTest(name = "seat {0} wins with {1}")
    @MethodSource("winningLines")
    void threeInARowWins(Seat seat, List<Integer> line) {
        List<Cell> cells = new ArrayList<>(Collections.nCopies(9, new Cell.Empty()));
        line.forEach(square -> cells.set(square, new Cell.Marked(seat)));

        assertThat(rules.outcome(new TicTacToeState(cells, SEAT_0)))
                .isEqualTo(new GameOutcome.Win(seat, TicTacToeOutcome.THREE_IN_A_ROW));
    }

    static Stream<Arguments> winningLines() {
        List<List<Integer>> lines =
                List.of(
                        List.of(0, 1, 2), List.of(3, 4, 5), List.of(6, 7, 8),
                        List.of(0, 3, 6), List.of(1, 4, 7), List.of(2, 5, 8),
                        List.of(0, 4, 8), List.of(2, 4, 6));
        return Stream.of(SEAT_0, SEAT_1)
                .flatMap(seat -> lines.stream().map(line -> Arguments.of(seat, line)));
    }

    @Test
    void fullBoardWithNoLineIsADraw() {
        assertThat(rules.outcome(state(DRAWN, SEAT_1)))
                .isEqualTo(new GameOutcome.Draw(TicTacToeOutcome.BOARD_FULL));
    }

    @Test
    void winOnTheNinthMoveIsAWinNotADraw() {
        TicTacToeState oneSquareLeft = state("010" + "101" + "10.", SEAT_0);

        TicTacToeState finished = applyLegal(oneSquareLeft, 8, SEAT_0);

        assertThat(rules.outcome(finished))
                .isEqualTo(new GameOutcome.Win(SEAT_0, TicTacToeOutcome.THREE_IN_A_ROW));
    }

    // Legal moves

    @Test
    void legalMoveMarksTheSquareAndPassesTheTurn() {
        TicTacToeState afterFirst = applyLegal(state(EMPTY, SEAT_0), 4, SEAT_0);
        assertThat(afterFirst).isEqualTo(state("..." + ".0." + "...", SEAT_1));

        TicTacToeState afterSecond = applyLegal(afterFirst, 0, SEAT_1);
        assertThat(afterSecond).isEqualTo(state("1.." + ".0." + "...", SEAT_0));
    }

    @Test
    void applyDoesNotChangeTheStateItWasGiven() {
        TicTacToeState before = state(EMPTY, SEAT_0);

        applyLegal(before, 4, SEAT_0);

        assertThat(before).isEqualTo(state(EMPTY, SEAT_0));
    }

    // Rejected moves

    @ParameterizedTest
    @ValueSource(ints = {-1, 9})
    void rejectsASquareThatIsNotOnTheBoard(int square) {
        assertRejected(state(EMPTY, SEAT_0), square, SEAT_0, TicTacToeRejection.OUT_OF_BOUNDS);
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 4})
    void rejectsAnOccupiedSquareWhoeverMarkedIt(int square) {
        TicTacToeState state = state("0.." + ".1." + "...", SEAT_0);

        assertRejected(state, square, SEAT_0, TicTacToeRejection.SQUARE_OCCUPIED);
    }

    @Test
    void rejectsAMoveOutOfTurn() {
        assertRejected(state(EMPTY, SEAT_0), 4, SEAT_1, CommonRejection.NOT_YOUR_TURN);
    }

    @Test
    void rejectsASeatThatIsNotInTheGame() {
        assertRejected(state(EMPTY, SEAT_0), 4, SEAT_NOT_IN_GAME, CommonRejection.INVALID_SEAT);
    }

    @Test
    void rejectsAnyMoveOnceTheGameIsWon() {
        assertRejected(state(WON_BY_SEAT_0, SEAT_1), 8, SEAT_1, CommonRejection.GAME_OVER);
    }

    @Test
    void rejectsAnyMoveOnceTheGameIsDrawn() {
        assertRejected(state(DRAWN, SEAT_1), 8, SEAT_1, CommonRejection.GAME_OVER);
    }

    // When several things are wrong: game over, then seat, bounds, turn, occupied

    @Test
    void gameOverIsReportedBeforeAnInvalidSeat() {
        assertRejected(
                state(WON_BY_SEAT_0, SEAT_1), 8, SEAT_NOT_IN_GAME, CommonRejection.GAME_OVER);
    }

    @Test
    void invalidSeatIsReportedBeforeOutOfBounds() {
        assertRejected(state(EMPTY, SEAT_0), 9, SEAT_NOT_IN_GAME, CommonRejection.INVALID_SEAT);
    }

    @Test
    void outOfBoundsIsReportedBeforeOutOfTurn() {
        assertRejected(state(EMPTY, SEAT_0), 9, SEAT_1, TicTacToeRejection.OUT_OF_BOUNDS);
    }

    @Test
    void outOfTurnIsReportedBeforeAnOccupiedSquare() {
        TicTacToeState state = state("0.." + "..." + "...", SEAT_1);

        assertRejected(state, 0, SEAT_0, CommonRejection.NOT_YOUR_TURN);
    }

    // Helpers

    private static TicTacToeState state(String board, Seat toMove) {
        List<Cell> cells =
                board.chars()
                        .<Cell>mapToObj(
                                c ->
                                        c == '.'
                                                ? new Cell.Empty()
                                                : new Cell.Marked(new Seat(c - '0')))
                        .toList();
        return new TicTacToeState(cells, toMove);
    }

    private TicTacToeState applyLegal(TicTacToeState state, int square, Seat seat) {
        return switch (rules.apply(state, new TicTacToeMove(square), seat)) {
            case MoveResult.Ok<TicTacToeState>(TicTacToeState next) -> next;
            case MoveResult.Rejected<TicTacToeState>(RejectionReason reason) ->
                    throw new AssertionError("Expected a legal move, got " + reason.code());
        };
    }

    private void assertRejected(
            TicTacToeState state, int square, Seat seat, RejectionReason expected) {
        assertThat(rules.apply(state, new TicTacToeMove(square), seat))
                .isEqualTo(new MoveResult.Rejected<TicTacToeState>(expected));
    }
}
