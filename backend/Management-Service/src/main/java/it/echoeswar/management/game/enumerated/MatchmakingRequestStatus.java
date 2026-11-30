package it.echoeswar.management.game.enumerated;

/**
 * Represents the persisted status of a matchmaking request.
 *
 * <p>Values must remain aligned with the SQL constraint on the
 * {@code matchmaking_requests}.</p>
 */
public enum MatchmakingRequestStatus {

    /**
     * The request is active and can be selected by the scheduler.
     */
    SEARCHING,

    /**
     * The request has been matched to a game.
     */
    MATCHED,

    /**
     * The player cancelled the request before being matched.
     */
    CANCELLED,

    /**
     * The request exceeded its maximum waiting time.
     */
    EXPIRED
}
