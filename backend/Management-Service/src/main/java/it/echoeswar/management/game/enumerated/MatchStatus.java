package it.echoeswar.management.game.enumerated;

/** Persistence states of a match while the engine is being executed. */
public enum MatchStatus {
    /** The match has been created but its asynchronous execution has not started. */
    PENDING,
    /** A worker claimed the match and is running the engine. */
    RUNNING,
    /** The engine produced a result and all completion side effects were persisted. */
    COMPLETED,
    /** The engine or its input failed before a result could be stored. */
    FAILED,
    /** Reserved state for an externally aborted execution. */
    ABORTED
}
