package com.echoeswars.contract;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/** Validates the production deck constraints before allocating card instances. */
public final class ChallengeDeckValidator {
    private ChallengeDeckValidator() {}

    public static void validate(JsonNode input) {
        Map<String, JsonNode> definitions = new HashMap<>();
        for (JsonNode card : input.path("cardDefinitions")) {
            definitions.put(card.path("cardCode").asText(), card);
        }
        for (JsonNode player : input.path("players")) {
            Map<String, Integer> copies = new HashMap<>();
            Set<String> echoes = new HashSet<>();
            long cost = 0;
            int size = 0;
            for (JsonNode entry : player.path("deck")) {
                String code = entry.path("cardCode").asText();
                JsonNode card = definitions.get(code);
                int quantity = entry.path("quantity").asInt();
                if (card == null || quantity < 1 || quantity > 3
                        || copies.merge(code, quantity, Integer::sum) > 3) {
                    throw new IllegalArgumentException("Invalid deck entry: " + code);
                }
                size += quantity;
                if (size > 30) throw new IllegalArgumentException("Deck exceeds 30 cards.");
                cost += (long) card.path("cost").asInt() * quantity;
                echoes.add(CardCodes.echo(card.path("echoCode").asText()).name());
            }
            if (size != 30 || cost > 98 || echoes.size() != 2) {
                throw new IllegalArgumentException("Deck requires 30 cards, two echoes and cost <= 98.");
            }
        }
    }
}
