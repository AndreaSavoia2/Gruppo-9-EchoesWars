package it.echoeswar.management.game.simulator;

import it.echoeswar.management.catalog.entity.Card;
import it.echoeswar.management.catalog.entity.Faction;
import it.echoeswar.management.catalog.entity.School;
import it.echoeswar.management.catalog.enumerated.EchoesCode;
import it.echoeswar.management.catalog.enumerated.SchoolCode;
import it.echoeswar.management.deck.entity.DeckCard;
import it.echoeswar.management.game.entity.Challenge;
import it.echoeswar.management.game.entity.GameRuleVersion;
import it.echoeswar.management.game.snapshot.MatchInputSnapshotFactory;
import it.echoeswar.management.user.entity.User;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SimulationServiceTest {

    private final ObjectMapper objectMapper = new ObjectMapper();
    private final SimulationService simulationService = new SimulationService(objectMapper);

    @Test
    void simulatesAValidProductionSnapshotDeterministically() {
        ObjectNode snapshot = validSnapshot();
        JsonNode originalSnapshot = snapshot.deepCopy();

        SimulationResult result = simulationService.simulate(snapshot);
        SimulationResult repeatedResult = simulationService.simulate(snapshot);

        assertEquals(originalSnapshot, snapshot);
        assertNotNull(result.result());
        assertTrue(result.playerOneFinalLife() >= 0);
        assertTrue(result.playerTwoFinalLife() >= 0);
        assertTrue(result.totalRounds() > 0);
        assertTrue(result.totalRounds() <= 25);
        assertEquals("1.1.0", result.engineVersion());
        assertNotNull(result.replay());
        assertTrue(result.replay().isObject());
        assertEquals(result, repeatedResult);
    }

    @Test
    void rejectsAMissingSnapshot() {
        assertThrows(IllegalArgumentException.class, () -> simulationService.simulate(null));
    }

    @Test
    void simulatesASnapshotGeneratedByMatchmaking() {
        MatchInputSnapshotFactory snapshotFactory = new MatchInputSnapshotFactory(objectMapper);
        Challenge challenge = Challenge.builder()
                .id(1L)
                .challengerUser(User.builder()
                        .id(UUID.fromString("00000000-0000-0000-0000-000000000001"))
                        .build())
                .challengedUser(User.builder()
                        .id(UUID.fromString("00000000-0000-0000-0000-000000000002"))
                        .build())
                .rulesVersion(GameRuleVersion.builder()
                        .id(1L)
                        .version(1)
                        .initialLife(20)
                        .maxRounds(25)
                        .active(true)
                        .build())
                .build();
        List<DeckCard> deckCards = validDeckCards();

        ObjectNode snapshot = snapshotFactory.createSnapshot(challenge, deckCards, deckCards);
        SimulationResult result = simulationService.simulate(snapshot);

        assertEquals(2, snapshot.path("players").size());
        assertEquals(10, snapshot.path("cardDefinitions").size());
        assertNotNull(result.result());
        assertNotNull(result.replay());
        assertEquals("1.1.0", result.engineVersion());
    }

    private ObjectNode validSnapshot() {
        ObjectNode snapshot = objectMapper.createObjectNode();
        snapshot.put("challengeId", "simulation-service-test");
        snapshot.put("rulesVersion", "1");
        snapshot.put("seed", 123456789L);

        ObjectNode rules = snapshot.putObject("rules");
        rules.put("initialLife", 20);
        rules.put("maxRounds", 25);

        ArrayNode cardDefinitions = snapshot.putArray("cardDefinitions");
        for (int index = 1; index <= 5; index++) {
            appendCardDefinition(cardDefinitions, "DOM" + index, "DOMINION", "WARRIOR");
            appendCardDefinition(cardDefinitions, "WIS" + index, "WISDOM", "MAGE");
        }

        ArrayNode players = snapshot.putArray("players");
        appendPlayer(players, "player-one");
        appendPlayer(players, "player-two");
        return snapshot;
    }

    private void appendCardDefinition(
            ArrayNode cardDefinitions,
            String cardCode,
            String echoCode,
            String schoolCode
    ) {
        ObjectNode definition = cardDefinitions.addObject();
        definition.put("cardCode", cardCode);
        definition.put("attack", 10);
        definition.put("defense", 1);
        definition.put("cost", 1);
        definition.put("echoCode", echoCode);
        definition.put("schoolCode", schoolCode);
        definition.putNull("effect");
    }

    private void appendPlayer(ArrayNode players, String playerId) {
        ObjectNode player = players.addObject();
        player.put("playerId", playerId);
        ArrayNode deck = player.putArray("deck");
        for (int index = 1; index <= 5; index++) {
            appendDeckEntry(deck, "DOM" + index);
            appendDeckEntry(deck, "WIS" + index);
        }
    }

    private void appendDeckEntry(ArrayNode deck, String cardCode) {
        ObjectNode entry = deck.addObject();
        entry.put("cardCode", cardCode);
        entry.put("quantity", 3);
    }

    private List<DeckCard> validDeckCards() {
        Faction dominion = Faction.builder().code(EchoesCode.DOMINION).build();
        Faction wisdom = Faction.builder().code(EchoesCode.WISDOM).build();
        School warrior = School.builder().code(SchoolCode.WARRIOR).build();
        School mage = School.builder().code(SchoolCode.MAGE).build();

        List<DeckCard> deckCards = new ArrayList<>();
        for (int index = 1; index <= 5; index++) {
            deckCards.add(deckCard("DOM" + index, dominion, warrior));
            deckCards.add(deckCard("WIS" + index, wisdom, mage));
        }
        return deckCards;
    }

    private DeckCard deckCard(String code, Faction faction, School school) {
        Card card = Card.builder()
                .code(code)
                .attack((byte) 10)
                .defense((byte) 1)
                .playCost((byte) 1)
                .faction(faction)
                .school(school)
                .build();
        return DeckCard.builder()
                .card(card)
                .quantity(3)
                .build();
    }
}
