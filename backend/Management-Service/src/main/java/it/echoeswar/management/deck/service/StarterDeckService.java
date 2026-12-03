package it.echoeswar.management.deck.service;

import it.echoeswar.management.catalog.payload.response.CardResponse;
import it.echoeswar.management.common.exception.ResourceConflictException;
import it.echoeswar.management.common.exception.ResourceNotFoundException;
import it.echoeswar.management.common.utils.FormatterString;
import it.echoeswar.management.deck.entity.Deck;
import it.echoeswar.management.deck.entity.DeckCard;
import it.echoeswar.management.deck.entity.DeckCardId;
import it.echoeswar.management.deck.entity.DeckFaction;
import it.echoeswar.management.deck.entity.DeckFactionId;
import it.echoeswar.management.deck.enumerated.DeckStatus;
import it.echoeswar.management.deck.enumerated.DeckType;
import it.echoeswar.management.deck.enumerated.StarterDeckCode;
import it.echoeswar.management.deck.payload.response.DeckDetailResponse;
import it.echoeswar.management.deck.payload.response.DeckFactionResponse;
import it.echoeswar.management.deck.payload.response.StarterDeckResponse;
import it.echoeswar.management.deck.repository.DeckCardRepository;
import it.echoeswar.management.deck.repository.DeckFactionRepository;
import it.echoeswar.management.deck.repository.DeckRepository;
import it.echoeswar.management.security.userdetails.CustomUserDetails;
import it.echoeswar.management.user.entity.User;
import it.echoeswar.management.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Reads the official starter templates and assigns exactly one of them to a player.
 *
 * <p>Templates are unowned {@link Deck} rows seeded by Flyway. A selection copies their normal
 * deck-card and deck-faction relationships into a user-owned STARTER deck; it never creates or
 * changes {@code UserCard} rows.</p>
 */
@Service
@RequiredArgsConstructor
public class StarterDeckService {

    private final DeckRepository deckRepository;
    private final DeckCardRepository deckCardRepository;
    private final DeckFactionRepository deckFactionRepository;
    private final UserRepository userRepository;

    /**
     * Lists every official starter deck with its persisted composition before a choice is made.
     */
    @Transactional(readOnly = true)
    public List<StarterDeckResponse> getAvailableStarterDecks() {
        return deckRepository
                .findAllByUserIsNullAndDeckTypeAndDeletedAtIsNullOrderByStarterCodeAsc(DeckType.STARTER)
                .stream()
                .map(this::toStarterDeckResponse)
                .toList();
    }

    /**
     * Makes the authenticated player's one-time starter-deck choice.
     *
     * <p>The user row is locked before the existing-selection check, which serializes concurrent
     * requests from the same account. The partial database unique index is a second line of
     * defense. The method is transactional, so a failure while copying factions or cards rolls
     * back the newly created personal deck as well.</p>
     *
     * @param userDetails trusted authenticated principal
     * @param starterCode chosen official template
     * @return the newly assigned, immutable personal deck with its full composition
     */
    @Transactional
    public DeckDetailResponse selectStarterDeck(
            CustomUserDetails userDetails,
            StarterDeckCode starterCode
    ) {
        if (starterCode == null) {
            throw new IllegalArgumentException("A starter deck code is required.");
        }

        UUID userId = userDetails.getId();
        User user = userRepository.findByIdForUpdate(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", "id", userId));

        if (deckRepository.existsByUserIdAndDeckType(userId, DeckType.STARTER)) {
            throw new ResourceConflictException("A starter deck has already been selected.");
        }

        Deck template = deckRepository
                .findByUserIsNullAndDeckTypeAndStarterCodeAndDeletedAtIsNull(
                        DeckType.STARTER,
                        starterCode
                )
                .orElseThrow(() -> new ResourceNotFoundException("Starter deck", "code", starterCode));

        List<DeckCard> templateCards = deckCardRepository.findAllByDeckIdWithCardDetails(template.getId());
        List<DeckFaction> templateFactions = deckFactionRepository
                .findAllByDeckIdOrderByFactionId(template.getId());
        validateTemplate(template, templateCards, templateFactions);

        Deck selectedDeck = deckRepository.saveAndFlush(
                Deck.builder()
                        .user(user)
                        .deckRule(template.getDeckRule())
                        .name(template.getName())
                        .status(DeckStatus.READY)
                        .deckType(DeckType.STARTER)
                        .starterCode(starterCode)
                        .build()
        );

        deckFactionRepository.saveAll(templateFactions.stream()
                .map(templateFaction -> DeckFaction.builder()
                        .id(new DeckFactionId(
                                selectedDeck.getId(),
                                templateFaction.getFaction().getId()
                        ))
                        .deck(selectedDeck)
                        .faction(templateFaction.getFaction())
                        .build())
                .toList());

        List<DeckCard> selectedCards = templateCards.stream()
                .map(templateCard -> DeckCard.builder()
                        .id(new DeckCardId(selectedDeck.getId(), templateCard.getCard().getId()))
                        .deck(selectedDeck)
                        .card(templateCard.getCard())
                        .quantity(templateCard.getQuantity())
                        .build())
                .toList();
        deckCardRepository.saveAll(selectedCards);

        return toDeckDetailResponse(selectedDeck, selectedCards, templateFactions);
    }

    private StarterDeckResponse toStarterDeckResponse(Deck template) {
        List<DeckCard> cards = deckCardRepository.findAllByDeckIdWithCardDetails(template.getId());
        List<DeckFaction> factions = deckFactionRepository.findAllByDeckIdOrderByFactionId(template.getId());
        validateTemplate(template, cards, factions);

        return StarterDeckResponse.builder()
                .code(template.getStarterCode())
                .name(FormatterString.capitalizeFirstLetter(template.getName()))
                .deckRuleId(template.getDeckRule().getId())
                .deckRuleCode(template.getDeckRule().getCode())
                .totalCards(totalCards(cards))
                .totalCost(totalCost(cards))
                .factions(toFactionResponses(factions))
                .cards(toCardResponses(cards))
                .build();
    }

    private DeckDetailResponse toDeckDetailResponse(
            Deck deck,
            List<DeckCard> cards,
            List<DeckFaction> factions
    ) {
        return DeckDetailResponse.builder()
                .id(deck.getId())
                .deckRuleId(deck.getDeckRule().getId())
                .deckRuleCode(deck.getDeckRule().getCode())
                .name(FormatterString.capitalizeFirstLetter(deck.getName()))
                .status(deck.getStatus())
                .deckType(deck.getDeckType())
                .starterCode(deck.getStarterCode())
                .totalCards(totalCards(cards))
                .totalCost(totalCost(cards))
                .factions(toFactionResponses(factions))
                .cards(toCardResponses(cards))
                .build();
    }

    private void validateTemplate(
            Deck template,
            List<DeckCard> cards,
            List<DeckFaction> factions
    ) {
        Set<Byte> factionIds = factions.stream()
                .map(deckFaction -> deckFaction.getFaction().getId())
                .collect(Collectors.toSet());
        if (template.getUser() != null
                || template.getDeckType() != DeckType.STARTER
                || template.getStarterCode() == null
                || template.getStatus() != DeckStatus.READY
                || cards.isEmpty()
                || factions.size() != template.getDeckRule().getRequiredFactionCount()
                || totalCards(cards) != template.getDeckRule().getExactCardCount()
                || totalCost(cards) > template.getDeckRule().getMaxTotalCost()
                || cards.stream().anyMatch(deckCard -> deckCard.getQuantity() <= 0
                        || deckCard.getQuantity() > Math.min(
                                template.getDeckRule().getMaxCopiesSameCard(),
                                deckCard.getCard().getMaxCopyDeck()
                        )
                        || !factionIds.contains(deckCard.getCard().getFaction().getId()))) {
            throw new IllegalStateException("The starter deck template is not valid.");
        }
    }

    private List<DeckFactionResponse> toFactionResponses(List<DeckFaction> factions) {
        return factions.stream()
                .map(deckFaction -> DeckFactionResponse.from(deckFaction.getFaction()))
                .toList();
    }

    private List<CardResponse> toCardResponses(List<DeckCard> cards) {
        return cards.stream()
                .map(deckCard -> CardResponse.from(deckCard.getCard(), deckCard.getQuantity()))
                .toList();
    }

    private int totalCards(List<DeckCard> cards) {
        return cards.stream().mapToInt(DeckCard::getQuantity).sum();
    }

    private int totalCost(List<DeckCard> cards) {
        return Math.toIntExact(cards.stream()
                .mapToLong(deckCard -> (long) deckCard.getCard().getPlayCost() * deckCard.getQuantity())
                .sum());
    }
}
