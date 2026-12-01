package it.echoeswar.management.game.simulator;

import com.echoeswars.factory.GameFactory;
import com.echoeswars.game.Game;
import com.echoeswars.game.MatchOutcome;
import com.echoeswars.io.MatchJsonWriter;
import com.fasterxml.jackson.core.JsonProcessingException;
import it.echoeswar.management.game.enumerated.MatchResult;
import lombok.RequiredArgsConstructor;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;

/**
 * Adapts persisted matchmaking snapshots to the Game Engine contract.
 *
 * <p>The management service and engine use different Jackson major versions. JSON is therefore
 * converted only at this boundary, keeping both modules independent and preserving the persisted
 * snapshot as the reproducible source of the simulation. The service builds the engine game,
 * plays it to completion, serializes the public result, and converts that result back to the
 * management-service JSON model.</p>
 */
@Service
@RequiredArgsConstructor
public class SimulationService {

    private static final com.fasterxml.jackson.databind.ObjectMapper ENGINE_OBJECT_MAPPER =
            new com.fasterxml.jackson.databind.ObjectMapper();

    private final ObjectMapper managementObjectMapper;

    /**
     * Executes a production match and normalizes its public result for persistence.
     *
     * @param inputSnapshot immutable rules, card, player, deck, and seed data
     * @return normalized outcome and replay for the match completion transaction
     */
    public SimulationResult simulate(JsonNode inputSnapshot) {
        if (inputSnapshot == null) {
            throw new IllegalArgumentException("The match input snapshot is required.");
        }

        // Convert only at the integration boundary, then let the engine own the simulation.
        Game game = new GameFactory().createChallenge(toEngineSnapshot(inputSnapshot));
        game.play();

        com.echoeswars.result.MatchResult engineResult = game.getMatchResult();
        if (engineResult.getStatus() != com.echoeswars.game.MatchStatus.COMPLETED) {
            throw new IllegalStateException("The Game Engine returned an incomplete match result.");
        }

        // Persist only the public replay contract; internal engine details do not cross the API.
        com.fasterxml.jackson.databind.JsonNode publicResult = new MatchJsonWriter()
                .toChallengeJson(engineResult);

        return new SimulationResult(
                toManagementResult(engineResult.getResult()),
                engineResult.getPlayerOneFinalLife(),
                engineResult.getPlayerTwoFinalLife(),
                engineResult.getRoundsPlayed(),
                toManagementReplay(publicResult),
                engineResult.getEngineVersion()
        );
    }

    /** Converts the management Jackson tree into the engine's Jackson tree. */
    private com.fasterxml.jackson.databind.JsonNode toEngineSnapshot(JsonNode inputSnapshot) {
        try {
            return ENGINE_OBJECT_MAPPER.readTree(inputSnapshot.toString());
        } catch (JsonProcessingException exception) {
            throw new IllegalArgumentException(
                    "The match input snapshot cannot be converted for the Game Engine.",
                    exception
            );
        }
    }

    /** Maps the engine outcome enum to the management-service enum. */
    private MatchResult toManagementResult(MatchOutcome engineResult) {
        if (engineResult == null) {
            throw new IllegalStateException("The Game Engine returned no match outcome.");
        }

        return switch (engineResult) {
            case PLAYER_ONE_WIN -> MatchResult.PLAYER_ONE_WIN;
            case PLAYER_TWO_WIN -> MatchResult.PLAYER_TWO_WIN;
            case DRAW -> MatchResult.DRAW;
        };
    }

    /** Extracts and converts the public replay into the management Jackson tree. */
    private JsonNode toManagementReplay(com.fasterxml.jackson.databind.JsonNode publicResult) {
        com.fasterxml.jackson.databind.JsonNode replay = publicResult.get("replay");
        if (replay == null || replay.isNull()) {
            throw new IllegalStateException("The Game Engine returned no replay.");
        }

        try {
            return managementObjectMapper.readTree(replay.toString());
        } catch (JacksonException exception) {
            throw new IllegalStateException("The Game Engine replay cannot be read by the management service.", exception);
        }
    }
}
