-- Player accounts. Standard SQL only: Phase 8 moves to Postgres.

CREATE TABLE users (
  id UUID PRIMARY KEY,
  username varchar(20) NOT NULL,
  username_normalized varchar(20) NOT NULL,
  pw_hash varchar(255) NOT NULL,
  created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP NOT NULL,

  CONSTRAINT uq_username UNIQUE (username_normalized)
);
