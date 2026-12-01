package it.echoeswar.management.game.enumerated;

/** Engine result expressed using the fixed player-one/player-two match positions. */
public enum MatchResult {
    /** Player one, the challenge initiator, won. */
    PLAYER_ONE_WIN,
    /** Player two, the invited or matched opponent, won. */
    PLAYER_TWO_WIN,
    /** Both players finished with the same outcome. */
    DRAW
}
