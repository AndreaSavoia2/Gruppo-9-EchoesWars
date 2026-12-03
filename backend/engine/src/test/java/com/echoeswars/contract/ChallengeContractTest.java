package com.echoeswars.contract;

import com.echoeswars.factory.GameFactory;
import com.echoeswars.io.MatchJsonWriter;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.junit.jupiter.api.Test;
import java.nio.file.Path;
import static org.junit.jupiter.api.Assertions.*;

class ChallengeContractTest {
    private final ObjectMapper mapper = new ObjectMapper();
    private final GameFactory factory = new GameFactory();

    private ObjectNode input() throws Exception {
        return (ObjectNode) mapper.readTree(Path.of("data/input/match.json").toFile());
    }

    @Test
    void shouldRejectShortDeck() throws Exception {
        var input = input();
        ((ObjectNode) input.path("players").get(0).path("deck").get(0)).put("quantity", 1);
        assertThrows(IllegalArgumentException.class, () -> factory.createChallenge(input));
    }

    @Test
    void shouldReturnDeterministicPublicDraw() throws Exception {
        var input = input();
        input.put("seed", Long.MAX_VALUE);
        ((ObjectNode) input.path("rules")).put("maxRounds", 1);
        var game = factory.createChallenge(input);
        game.play();
        var writer = new MatchJsonWriter();
        var output = writer.toChallengeJson(game.getMatchResult());
        assertEquals("DRAW", output.path("result").asText());
        assertTrue(output.path("winnerUserId").isNull());
        assertEquals(1, output.path("totalRounds").asInt());
        assertFalse(output.toString().contains("\"cardId\""));
        assertTrue(output.toString().contains("\"cardCode\""));
        var repeated = factory.createChallenge(input);
        repeated.play();
        assertEquals(output, writer.toChallengeJson(repeated.getMatchResult()));
        assertEquals("DRAW", output.path("result").asText());
        assertEquals("ROUND_LIMIT", output.path("endReason").asText());
    }
}
