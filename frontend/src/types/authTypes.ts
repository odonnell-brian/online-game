// These mirror the backend's DTOs and must be kept in sync with them by hand.

export interface User {
  id: string;
  username: string;
}

/** What login and register both send. */
export interface Credentials {
  username: string;
  password: string;
}
