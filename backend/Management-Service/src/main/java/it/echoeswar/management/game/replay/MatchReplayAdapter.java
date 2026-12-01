package it.echoeswar.management.game.replay;

import it.echoeswar.management.catalog.entity.Card;
import it.echoeswar.management.catalog.payload.response.CardResponse;
import it.echoeswar.management.catalog.repository.CardRepository;
import it.echoeswar.management.game.entity.Challenge;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.ObjectNode;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Prepares the match replay for the HTTP response without changing the engine or stored replay.
 * Each card is described once as a {@link CardResponse}; replay states retain only card identity
 * and mutable state, while events continue to refer to card codes and instance identifiers.
 */
@Component
@RequiredArgsConstructor
public class MatchReplayAdapter {

    private static final String[] STATIC_CARD_FIELDS = {
            "attack", "defense", "cost", "echoCode", "schoolCode", "effect"
    };
    private static final String[] CARD_COLLECTIONS = {"deck", "discardPile"};

    private final CardRepository cardRepository;

    /**
     * Builds a replay view for an authorized participant. Combat values come from the immutable
     * match input snapshot; names, artwork, and icons come from the current card catalog.
     */
    public MatchReplayContent prepare(Challenge challenge, JsonNode storedReplay) {
        if (storedReplay == null) {
            return new MatchReplayContent(null, List.of());
        }

        JsonNode snapshot = challenge.getInputSnapshot();
        if (snapshot == null || !snapshot.path("cardDefinitions").isArray()) {
            throw new IllegalStateException("The match card snapshot is not available.");
        }

        Map<String, JsonNode> snapshotCards = new LinkedHashMap<>();
        for (JsonNode definition : snapshot.path("cardDefinitions")) {
            String code = definition.path("cardCode").asText();
            if (code.isBlank() || snapshotCards.putIfAbsent(code, definition) != null) {
                throw new IllegalStateException("The match card snapshot contains an invalid card code.");
            }
        }

        Map<String, Card> catalogCards = new HashMap<>();
        for (Card card : cardRepository.findAllByCodeIn(snapshotCards.keySet())) {
            catalogCards.put(card.getCode(), card);
        }

        List<CardResponse> cardDefinitions = new ArrayList<>(snapshotCards.size());
        for (Map.Entry<String, JsonNode> entry : snapshotCards.entrySet()) {
            Card card = catalogCards.get(entry.getKey());
            if (card == null) {
                throw new IllegalStateException("The catalog card " + entry.getKey() + " is not available.");
            }
            JsonNode definition = entry.getValue();
            cardDefinitions.add(CardResponse.from(card).toBuilder()
                    .code(entry.getKey())
                    .attack((byte) definition.path("attack").asInt())
                    .defense((byte) definition.path("defense").asInt())
                    .cost((byte) definition.path("cost").asInt())
                    .echoesCode(definition.path("echoCode").asText())
                    .schoolCode(definition.path("schoolCode").asText())
                    .effectCode(definition.path("effect").isNull()
                            ? null : definition.path("effect").asText())
                    .build());
        }

        // Only the copied response is compacted. The persisted replay remains suitable for any
        // existing consumer that expects the full engine output.
        JsonNode replay = storedReplay.deepCopy();
        stripStaticFields(replay.path("initialState"), snapshotCards.keySet());
        stripStaticFields(replay.path("finalState"), snapshotCards.keySet());
        return new MatchReplayContent(replay, List.copyOf(cardDefinitions));
    }

    private void stripStaticFields(JsonNode state, Set<String> cardCodes) {
        for (JsonNode player : state.path("players")) {
            stripCard(player.path("activeCard"), cardCodes);
            for (String collection : CARD_COLLECTIONS) {
                for (JsonNode card : player.path(collection)) {
                    stripCard(card, cardCodes);
                }
            }
        }
    }

    private void stripCard(JsonNode node, Set<String> cardCodes) {
        if (!(node instanceof ObjectNode card)) {
            return;
        }
        String code = card.path("cardCode").asText();
        if (!cardCodes.contains(code)) {
            throw new IllegalStateException("The replay references an unknown card: " + code);
        }
        for (String field : STATIC_CARD_FIELDS) {
            card.remove(field);
        }
    }

    /** The transformed replay and its unique, complete card definitions. */
    public record MatchReplayContent(JsonNode replay, List<CardResponse> cardDefinitions) {
    }
}
