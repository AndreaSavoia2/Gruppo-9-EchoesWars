package it.echoeswar.management.game.replay;

import it.echoeswar.management.catalog.entity.Card;
import it.echoeswar.management.catalog.entity.Effect;
import it.echoeswar.management.catalog.entity.Faction;
import it.echoeswar.management.catalog.entity.School;
import it.echoeswar.management.catalog.entity.Tier;
import it.echoeswar.management.catalog.enumerated.EchoesCode;
import it.echoeswar.management.catalog.enumerated.EffectCode;
import it.echoeswar.management.catalog.enumerated.SchoolCode;
import it.echoeswar.management.catalog.enumerated.TierCode;
import it.echoeswar.management.catalog.payload.response.CardResponse;
import it.echoeswar.management.catalog.repository.CardRepository;
import it.echoeswar.management.game.entity.Challenge;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class MatchReplayAdapterTest {

    private final ObjectMapper objectMapper = new ObjectMapper();
    private final CardRepository cardRepository = mock(CardRepository.class);
    private final MatchReplayAdapter adapter = new MatchReplayAdapter(cardRepository);

    @Test
    void suppliesEachCompleteCardOnceAndKeepsOnlyMutableStateOnInstances() {
        Challenge challenge = Challenge.builder().id(88L).build();
        challenge.initializeInputSnapshot(objectMapper.readTree("""
                {"cardDefinitions":[
                  {"cardCode":"DOM01","attack":4,"defense":6,"cost":2,
                   "echoCode":"DOMINION","schoolCode":"WARRIOR","effect":"GUARDIAN"}
                ]}
                """));
        JsonNode storedReplay = objectMapper.readTree("""
                {
                  "players":[{"playerId":"one"},{"playerId":"two"}],
                  "initialState":{"players":[
                    {"deck":[
                      {"instanceId":"one-1","cardCode":"DOM01","attack":4,"defense":6,
                       "cost":2,"echoCode":"DOMINION","schoolCode":"WARRIOR",
                       "effect":"GUARDIAN","currentDefense":6},
                      {"instanceId":"one-2","cardCode":"DOM01","attack":4,"defense":6,
                       "cost":2,"echoCode":"DOMINION","schoolCode":"WARRIOR",
                       "effect":"GUARDIAN","currentDefense":6}
                    ],"discardPile":[]},
                    {"deck":[],"discardPile":[],"activeCard":null}
                  ]},
                  "rounds":[{"round":1,"events":[{"type":"CARDS_DRAWN",
                    "cards":[{"instanceId":"one-1","cardCode":"DOM01"}]}]}],
                  "finalState":{"players":[
                    {"deck":[],"discardPile":[],"activeCard":
                      {"instanceId":"one-1","cardCode":"DOM01","attack":4,"defense":6,
                       "cost":2,"echoCode":"DOMINION","schoolCode":"WARRIOR",
                       "effect":"GUARDIAN","currentDefense":3}},
                    {"deck":[],"discardPile":[]}
                  ]}
                }
                """);
        JsonNode unchangedReplay = storedReplay.deepCopy();

        Faction faction = Faction.builder().id((byte) 1).code(EchoesCode.DOMINION)
                .nameIt("dominio").nameEn("dominion").colorHex("#8B0000")
                .iconDeskUrl("https://example.test/faction-desk.png")
                .iconMobileUrl("https://example.test/faction-mobile.png").build();
        School school = School.builder().id((byte) 2).code(SchoolCode.WARRIOR)
                .nameIt("guerriero").nameEn("warrior")
                .iconDeskUrl("https://example.test/school-desk.png")
                .iconMobileUrl("https://example.test/school-mobile.png").build();
        Tier tier = Tier.builder().id((byte) 3).code(TierCode.RARE).level(2)
                .nameIt("raro").nameEn("rare")
                .frameUrl("https://example.test/frame.png")
                .maskUrl("https://example.test/mask.png").build();
        Effect effect = Effect.builder().code(EffectCode.GUARDIAN)
                .nameIt("guardiano").nameEn("guardian").build();
        Card card = Card.builder().id(12L).code("DOM01").nameIt("difensore")
                .nameEn("defender").attack((byte) 9).defense((byte) 9)
                .playCost((byte) 9).imageUrl("https://example.test/illustration.png")
                .faction(faction).school(school).tier(tier).effect(effect).build();
        when(cardRepository.findAllByCodeIn(anyCollection())).thenReturn(List.of(card));

        MatchReplayAdapter.MatchReplayContent result = adapter.prepare(challenge, storedReplay);

        assertEquals(1, result.cardDefinitions().size());
        CardResponse definition = result.cardDefinitions().getFirst();
        assertEquals("DOM01", definition.code());
        assertEquals("Defender", definition.nameEn());
        assertEquals(4, definition.attack());
        assertEquals(6, definition.defense());
        assertEquals(2, definition.cost());
        assertEquals("GUARDIAN", definition.effectCode());
        assertEquals("https://example.test/illustration.png", definition.illustrationUrl());
        assertEquals("https://example.test/frame.png", definition.frameUrl());
        assertEquals("https://example.test/mask.png", definition.frameMaskUrl());
        assertEquals("https://example.test/faction-desk.png", definition.echoesIconDeskUrl());
        assertEquals("https://example.test/faction-mobile.png", definition.echoesIconMobileUrl());
        assertEquals("https://example.test/school-desk.png", definition.schoolIconDeskUrl());
        assertEquals("https://example.test/school-mobile.png", definition.schoolIconMobileUrl());

        JsonNode initialCard = result.replay().path("initialState")
                .path("players").get(0).path("deck").get(0);
        JsonNode finalCard = result.replay().path("finalState")
                .path("players").get(0).path("activeCard");
        assertEquals("DOM01", initialCard.path("cardCode").asText());
        assertEquals("one-1", initialCard.path("instanceId").asText());
        assertFalse(initialCard.has("attack"));
        assertFalse(initialCard.has("defense"));
        assertFalse(initialCard.has("echoCode"));
        assertFalse(initialCard.has("effect"));
        assertFalse(finalCard.has("attack"));
        assertEquals(3, finalCard.path("currentDefense").asInt());
        assertEquals("DOM01", result.replay().path("rounds").get(0)
                .path("events").get(0).path("cards").get(0).path("cardCode").asText());
        assertEquals(unchangedReplay, storedReplay);
        verify(cardRepository).findAllByCodeIn(Set.of("DOM01"));
    }

    @Test
    void doesNotLoadCardsBeforeTheReplayExists() {
        MatchReplayAdapter.MatchReplayContent result = adapter.prepare(
                Challenge.builder().id(88L).build(), null
        );

        assertNull(result.replay());
        assertEquals(List.of(), result.cardDefinitions());
        verifyNoInteractions(cardRepository);
    }
}
