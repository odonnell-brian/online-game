package com.brian.onlinegame.exception;

import com.brian.onlinegame.core.model.RejectionReason;

/** Thrown at the HTTP layer when the rules reject a move. Mapped to 422. */
public class MoveRejectedException extends RuntimeException {

    private final RejectionReason reason;

    public MoveRejectedException(RejectionReason reason) {
        super("Move rejected: " + reason.code());
        this.reason = reason;
    }

    public RejectionReason getReason() {
        return reason;
    }
}
