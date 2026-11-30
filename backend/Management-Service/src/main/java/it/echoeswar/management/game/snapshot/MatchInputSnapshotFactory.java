package it.echoeswar.management.game.snapshot;

import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;
import it.echoeswar.management.catalog.entity.Card;
import it.echoeswar.management.deck.entity.DeckCard;
import it.echoeswar.management.game.entity.Challenge;
import it.echoeswar.management.game.entity.GameRuleVersion;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.security.SecureRandom;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Builds the immutable JSON contract that the Game Engine will consume in a later phase.
 */
@Component
@RequiredArgsConstructor
public class MatchInputSnapshotFactory {

    private static final SecureRandom RANDOM = new SecureRandom();

    private final ObjectMapper objectMapper;

    /**
     * Creates the complete snapshot of an already persisted challenge.
     *
     * <p>The current engine does not yet read this contract. It is built by the management service
     * to retain reproducible input that is independent of future catalog changes.</p>
     */
    public ObjectNode createSnapshot(
            Challenge challenge,
            List<DeckCard> playerOneDeck,
            List<DeckCard> playerTwoDeck
    ) {
        if (challenge.getId() == null) {
            throw new IllegalArgumentException("The challenge must be saved before creating its snapshot.");
        }
        if (playerOneDeck.isEmpty() || playerTwoDeck.isEmpty()) {
            throw new IllegalArgumentException("A match deck contains no cards.");
        }

        GameRuleVersion rulesVersion = challenge.getRulesVersion();
        ObjectNode snapshot = objectMapper.createObjectNode();
        snapshot.put("challengeId", String.valueOf(challenge.getId()));
        snapshot.put("rulesVersion", String.valueOf(rulesVersion.getVersion()));
        appendRules(snapshot.putObject("rules"), rulesVersion);

        Map<String, Card> cardsByCode = collectCardDefinitions(playerOneDeck, playerTwoDeck);
        appendCardDefinitions(snapshot.putArray("cardDefinitions"), cardsByCode);

        ArrayNode players = snapshot.putArray("players");
        appendPlayer(
                players,
                challenge.getChallengerUser().getId().toString(),
                playerOneDeck
        );
        appendPlayer(
                players,
                challenge.getChallengedUser().getId().toString(),
                playerTwoDeck
        );

        // The seed remains in the snapshot to make a future simulation reproducible.
        snapshot.put("seed", RANDOM.nextLong());
        return snapshot;
    }

    private void appendRules(ObjectNode rulesNode, GameRuleVersion rulesVersion) {
        rulesNode.put("id", rulesVersion.getId());
        rulesNode.put("version", rulesVersion.getVersion());
        rulesNode.put("initialLife", rulesVersion.getInitialLife());
        rulesNode.put("maxRounds", rulesVersion.getMaxRounds());
        rulesNode.put("isActive", rulesVersion.isActive());
    }

    private Map<String, Card> collectCardDefinitions(
            List<DeckCard> playerOneDeck,
            List<DeckCard> playerTwoDeck
    ) {
        Map<String, Card> cardsByCode = new LinkedHashMap<>();
        playerOneDeck.stream()
                .map(DeckCard::getCard)
                .sorted(Comparator.comparing(Card::getCode))
                .forEach(card -> cardsByCode.putIfAbsent(card.getCode(), card));
        playerTwoDeck.stream()
                .map(DeckCard::getCard)
                .sorted(Comparator.comparing(Card::getCode))
                .forEach(card -> cardsByCode.putIfAbsent(card.getCode(), card));
        return cardsByCode;
    }

    private void appendCardDefinitions(ArrayNode definitions, Map<String, Card> cardsByCode) {
        cardsByCode.values().forEach(card -> {
            ObjectNode definition = definitions.addObject();
            definition.put("cardCode", card.getCode());
            definition.put("attack", card.getAttack());
            definition.put("defense", card.getDefense());
            definition.put("cost", card.getPlayCost());
            definition.put("echoCode", card.getFaction().getCode().name());
            definition.put("schoolCode", card.getSchool().getCode().name());
            if (card.getEffect() == null) {
                definition.putNull("effect");
            } else {
                definition.put("effect", card.getEffect().getCode().name());
            }
        });
    }

    private void appendPlayer(ArrayNode players, String playerId, List<DeckCard> deckCards) {
        ObjectNode player = players.addObject();
        player.put("playerId", playerId);
        ArrayNode deck = player.putArray("deck");
        deckCards.stream()
                .sorted(Comparator.comparing(deckCard -> deckCard.getCard().getCode()))
                .forEach(deckCard -> {
                    ObjectNode card = deck.addObject();
                    card.put("cardCode", deckCard.getCard().getCode());
                    card.put("quantity", deckCard.getQuantity());
                });
    }
}
