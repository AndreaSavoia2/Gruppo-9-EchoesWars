package it.echoeswar.management.game.enumerated;

/** Lifecycle states of a direct friend challenge. */
public enum ChallengeStatus {
    /** The invitation is waiting for the invited player to choose a deck. */
    PENDING,
    /** The invited player accepted and the challenge can produce a match. */
    ACCEPTED,
    /** The invited player rejected the invitation. */
    REJECTED,
    /** The challenger cancelled the invitation before acceptance. */
    CANCELLED,
    /** The invitation exceeded its optional lifetime. */
    EXPIRED
}
