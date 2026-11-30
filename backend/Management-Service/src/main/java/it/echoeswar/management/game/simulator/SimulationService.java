package it.echoeswar.management.game.simulator;

import tools.jackson.databind.JsonNode;
import org.springframework.stereotype.Service;

/**
 * Isolated integration point for the Game Engine.
 *
 * <p>The current engine cannot yet consume the JSON snapshot persisted by the management service.
 * Its evolution will take place in a separate module. Once the contract is compatible,
 * this service will map the snapshot for the engine without involving matchmaking.</p>
 */
@Service
public class SimulationService {

    /**
     * Runs a simulation when the engine supports the future snapshot contract.
     */
    public SimulationResult simulate(JsonNode inputSnapshot) {
        if (inputSnapshot == null) {
            throw new IllegalArgumentException("The match input snapshot is required.");
        }

        throw new UnsupportedOperationException(
                "The Game Engine is not yet compatible with the matchmaking JSON contract."
        );
    }
}
