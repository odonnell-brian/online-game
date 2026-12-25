import { LocalGameState } from "../types/localGameTypes";
import { request } from "./http";

const BASE_URL = "/api/local";

const newGame = () => request<LocalGameState>(`${BASE_URL}/new`);

/** Sends the whole state with the move, because the server stores nothing. */
const move = ({ cells, toMove }: LocalGameState, square: number) =>
  request<LocalGameState>(`${BASE_URL}/move`, {
    method: "POST",
    body: JSON.stringify({ cells, toMove, square }),
  });

export const localGameApi = {
  newGame,
  move,
};
