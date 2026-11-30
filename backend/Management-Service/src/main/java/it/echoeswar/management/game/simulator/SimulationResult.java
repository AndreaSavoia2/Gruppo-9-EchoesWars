package it.echoeswar.management.game.simulator;

import tools.jackson.databind.JsonNode;
import it.echoeswar.management.game.enumerated.MatchResult;

/**
 * Normalized result returned to the management service by the engine adapter.
 */
public record SimulationResult(
        MatchResult result,
        int playerOneFinalLife,
        int playerTwoFinalLife,
        int totalRounds,
        JsonNode replay,
        String engineVersion
) {

    public SimulationResult {
        if (result == null) {
            throw new IllegalArgumentException("The simulation result is required.");
        }
        if (playerOneFinalLife < 0 || playerTwoFinalLife < 0 || totalRounds < 0) {
            throw new IllegalArgumentException("Final life totals and rounds cannot be negative.");
        }
        replay = replay == null ? null : replay.deepCopy();
    }

    @Override
    public JsonNode replay() {
        return replay == null ? null : replay.deepCopy();
    }
}
