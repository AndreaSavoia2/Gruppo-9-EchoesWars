package it.echoeswar.management.game.simulator;

import tools.jackson.databind.JsonNode;
import it.echoeswar.management.game.enumerated.MatchResult;

/**
 * Normalized result returned to the management service by the engine adapter.
 *
 * <p>The record separates the engine's representation from persistence. It contains the logical
 * outcome, final life totals, rounds, public replay, and engine version. The compact constructor
 * validates scalar values and copies the replay; the accessor returns another copy so callers
 * cannot mutate the result held by a completion transaction.</p>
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
        // Validate the engine boundary before any persistence code consumes the result.
        if (result == null) {
            throw new IllegalArgumentException("The simulation result is required.");
        }
        if (playerOneFinalLife < 0 || playerTwoFinalLife < 0 || totalRounds < 0) {
            throw new IllegalArgumentException("Final life totals and rounds cannot be negative.");
        }
        // Jackson nodes are mutable, therefore both the input and accessor are defensive copies.
        replay = replay == null ? null : replay.deepCopy();
    }

    @Override
    public JsonNode replay() {
        return replay == null ? null : replay.deepCopy();
    }
}
