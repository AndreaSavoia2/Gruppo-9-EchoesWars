package com.echoeswars.factory;

import com.echoeswars.game.Game;
import com.echoeswars.replay.Replay;
import com.echoeswars.replay.ReplayRound;
import com.echoeswars.replay.ReplayStateReconstructor;
import com.echoeswars.result.MatchResult;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class MatchJsonContractTest {
    private final ObjectMapper mapper = new ObjectMapper();
    private final GameFactory factory = new GameFactory();

    private JsonNode validInput() throws Exception {
        return mapper.readTree("""
            {
              "challengeId":"contract-test", "seed":42, "rulesVersion":"1.3", "rules":{"initialLife":10,"maxRounds":100},
              "cardDefinitions":[
                {"cardCode":"A","attack":3,"defense":5,"cost":1,"echoCode":"DOMINIO","schoolCode":"GUERRIERI","effect":"NONE"},
                {"cardCode":"B","attack":2,"defense":6,"cost":1,"echoCode":"SAPIENZA","schoolCode":"MAGHI","effect":"NONE"}
              ],
              "players":[
                {"playerId":"p1","deck":[{"cardCode":"A","quantity":3}]},
                {"playerId":"p2","deck":[{"cardCode":"B","quantity":3}]}
              ]
            }
            """);
    }

    @Test
    void shouldRoundTripEntireMatchOutput() throws Exception {
        Game game = factory.create(validInput());
        game.play();
        MatchResult result = game.getMatchResult();
        JsonNode output = mapper.valueToTree(result);
        assertEquals("contract-test", output.get("challengeId").asText());
        assertTrue(output.has("replay"));

        Replay replay = mapper.treeToValue(output.get("replay"), Replay.class);
        ReplayStateReconstructor reconstructor =
                new ReplayStateReconstructor(replay.getInitialState());
        for (ReplayRound round : replay.getRounds()) {
            reconstructor.applyRound(round);
        }
        assertEquals(mapper.valueToTree(replay.getFinalState()),
                mapper.valueToTree(reconstructor.snapshot()));
        assertEquals(output.get("replay"), mapper.valueToTree(replay));
    }

    @Test
    void shouldRejectMissingAndInvalidInputFields() throws Exception {
        JsonNode missingMatchId = validInput();
        ((com.fasterxml.jackson.databind.node.ObjectNode) missingMatchId).remove("challengeId");
        assertTrue(assertThrows(IllegalArgumentException.class,
                () -> factory.create(missingMatchId)).getMessage().contains("challengeId"));

        JsonNode invalidSeed = validInput();
        ((com.fasterxml.jackson.databind.node.ObjectNode) invalidSeed).put("seed", "wrong");
        assertTrue(assertThrows(IllegalArgumentException.class,
                () -> factory.create(invalidSeed)).getMessage().contains("seed"));

        JsonNode invalidQuantity = validInput();
        ((com.fasterxml.jackson.databind.node.ObjectNode) invalidQuantity.get("players").get(0)
                .get("deck").get(0)).put("quantity", -1);
        assertTrue(assertThrows(IllegalArgumentException.class,
                () -> factory.create(invalidQuantity)).getMessage().contains("quantity"));

        JsonNode invalidDefinitions = validInput();
        ((com.fasterxml.jackson.databind.node.ObjectNode) invalidDefinitions).remove("cardDefinitions");
        assertTrue(assertThrows(IllegalArgumentException.class,
                () -> factory.create(invalidDefinitions)).getMessage().contains("cardDefinitions"));
    }
    @Test
    void shouldUseDynamicRulesAndReturnCompletedDraw() throws Exception {
        var input = (com.fasterxml.jackson.databind.node.ObjectNode) validInput();
        input.put("seed", Long.MAX_VALUE);
        input.putObject("rules").put("initialLife", 20).put("maxRounds", 1);
        var card = (com.fasterxml.jackson.databind.node.ObjectNode) input.path("cardDefinitions").get(0);
        card.put("echoCode", "DOMINION").put("schoolCode", "WARRIOR").putNull("effect");
        var second = (com.fasterxml.jackson.databind.node.ObjectNode) input.path("cardDefinitions").get(1);
        second.put("echoCode", "WISDOM").put("schoolCode", "MAGE").put("effect", "ASSAULT");
        Game game = factory.create(input);
        game.play();
        JsonNode output = mapper.valueToTree(game.getMatchResult());
        assertEquals("COMPLETED", output.path("status").asText());
        assertEquals("DRAW", output.path("result").asText());
        assertTrue(output.path("winnerUserId").isNull());
        assertEquals(1, output.path("totalRounds").asInt());
        assertEquals("1.1.0", output.path("engineVersion").asText());
        assertEquals(20, output.path("replay").path("players").get(0).path("initialLife").asInt());
        assertTrue(output.path("replay").has("finalState"));
        assertFalse(output.has("matchId"));
        assertFalse(output.has("currentLife"));
        Game repeated = factory.create(input);
        repeated.play();
        assertEquals(output, mapper.valueToTree(repeated.getMatchResult()));
    }
}
