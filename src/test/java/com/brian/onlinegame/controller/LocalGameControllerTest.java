package com.brian.onlinegame.controller;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.brian.onlinegame.config.GameConfig;
import com.brian.onlinegame.config.SecurityConfig;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.util.stream.Collectors;

/**
 * Uses the real rules, since they are pure functions with nothing to mock. Boards are written as 9 characters, row by row: {@code 0} and
 * {@code 1} are squares marked by that seat, and {@code .} is an empty square.
 */
@WebMvcTest(LocalGameController.class)
@Import({GameConfig.class, SecurityConfig.class})
class LocalGameControllerTest {

    private static final String EMPTY = "..." + "..." + "...";

    @Autowired private MockMvc mvc;

    @Test
    void new_returnsAnEmptyBoardWithSeat0ToMove() throws Exception {
        mvc.perform(get("/api/local/new"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.cells.length()").value(9))
                .andExpect(jsonPath("$.cells[?(@.seat != null)]").isEmpty())
                .andExpect(jsonPath("$.toMove").value(0))
                .andExpect(jsonPath("$.outcome.status").value("IN_PROGRESS"))
                .andExpect(jsonPath("$.outcome.winner").value(nullValue()))
                .andExpect(jsonPath("$.outcome.reason").value(nullValue()));
    }

    // Legal moves

    @Test
    void move_returnsTheUpdatedBoardAndPassesTheTurn() throws Exception {
        move("0.." + "..." + "...", 1, 4)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.cells[*].seat", contains(0, null, null, null, 1, null, null, null, null)))
                .andExpect(jsonPath("$.toMove").value(0))
                .andExpect(jsonPath("$.outcome.status").value("IN_PROGRESS"));
    }

    @Test
    void move_reportsAWin() throws Exception {
        move("00." + "11." + "...", 0, 2)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.outcome.status").value("WIN"))
                .andExpect(jsonPath("$.outcome.winner").value(0))
                .andExpect(jsonPath("$.outcome.reason").value("THREE_IN_A_ROW"));
    }

    @Test
    void move_reportsADraw() throws Exception {
        move("010" + "011" + "10.", 0, 8)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.outcome.status").value("DRAW"))
                .andExpect(jsonPath("$.outcome.winner").value(nullValue()))
                .andExpect(jsonPath("$.outcome.reason").value("BOARD_FULL"));
    }

    // Rejected moves

    @ParameterizedTest(name = "{3}")
    @CsvSource({
        "0........, 1, 0, SQUARE_OCCUPIED",
        "........., 0, 9, OUT_OF_BOUNDS",
        "00011...., 1, 8, GAME_OVER",
        "........., 2, 4, INVALID_SEAT",
    })
    void move_illegalMoveReturns422WithTheReason(String board, int toMove, int square, String reason) throws Exception {
        move(board, toMove, square)
                .andExpect(status().isUnprocessableContent())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.title").value("Move rejected"))
                .andExpect(jsonPath("$.reason").value(reason));
    }

    // Requests that cannot be turned into a state

    @ParameterizedTest
    @ValueSource(strings = {"", "........", ".........."})
    void move_boardWithoutNineSquaresReturns400(String board) throws Exception {
        move(board, 0, 4)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("cells"))
                .andExpect(jsonPath("$.errors[0].message").value("must contain exactly 9 squares"));
    }

    @Test
    void move_nullSquareOnTheBoardReturns400() throws Exception {
        String cells = cells(EMPTY).replaceFirst("\\{[^}]*}", "null");

        moveJson("{\"cells\":%s,\"toMove\":0,\"square\":4}".formatted(cells))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("cells[0]"));
    }

    @Test
    void move_negativeSeatOnTheBoardReturns400() throws Exception {
        String cells = cells(EMPTY).replaceFirst("null", "-1");

        moveJson("{\"cells\":%s,\"toMove\":0,\"square\":4}".formatted(cells))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("cells[0].seat"));
    }

    @Test
    void move_negativeSeatToMoveReturns400() throws Exception {
        move(EMPTY, -1, 4).andExpect(status().isBadRequest()).andExpect(jsonPath("$.errors[0].field").value("toMove"));
    }

    @Test
    void move_missingFieldsReturn400() throws Exception {
        moveJson("{}").andExpect(status().isBadRequest()).andExpect(jsonPath("$.errors.length()").value(3));
    }

    @Test
    void move_malformedJsonReturns400Problem() throws Exception {
        moveJson("{oops").andExpect(status().isBadRequest()).andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON));
    }

    @Test
    void move_validationFailureReturnsAProblem() throws Exception {
        moveJson("{}")
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.title").value("Validation failed"))
                .andExpect(jsonPath("$.detail").value("One or more fields are invalid."));
    }

    // Helpers

    private ResultActions move(String board, int toMove, int square) throws Exception {
        return moveJson("{\"cells\":%s,\"toMove\":%d,\"square\":%d}".formatted(cells(board), toMove, square));
    }

    private ResultActions moveJson(String json) throws Exception {
        return mvc.perform(post("/api/local/move").contentType(MediaType.APPLICATION_JSON).content(json));
    }

    private static String cells(String board) {
        return board.chars()
                .mapToObj(c -> "{\"seat\":%s}".formatted(c == '.' ? "null" : (char) c))
                .collect(Collectors.joining(",", "[", "]"));
    }
}
