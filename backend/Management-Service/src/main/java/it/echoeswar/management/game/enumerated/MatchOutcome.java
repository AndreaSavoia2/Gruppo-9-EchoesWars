package it.echoeswar.management.game.enumerated;

/** Result of a completed match from the authenticated player's perspective. */
public enum MatchOutcome {
    /** The authenticated player won. */
    WIN,
    /** The authenticated player lost. */
    LOSS,
    /** The match ended without a winner. */
    DRAW
}
