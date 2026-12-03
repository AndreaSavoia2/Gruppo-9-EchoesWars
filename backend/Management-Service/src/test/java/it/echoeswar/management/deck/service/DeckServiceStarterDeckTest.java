package it.echoeswar.management.deck.service;

import it.echoeswar.management.catalog.entity.Card;
import it.echoeswar.management.catalog.entity.Faction;
import it.echoeswar.management.catalog.repository.FactionRepository;
import it.echoeswar.management.collection.entity.UserCard;
import it.echoeswar.management.collection.entity.UserCardId;
import it.echoeswar.management.collection.repository.UserCardRepository;
import it.echoeswar.management.common.exception.ResourceConflictException;
import it.echoeswar.management.deck.entity.Deck;
import it.echoeswar.management.deck.entity.DeckRule;
import it.echoeswar.management.deck.enumerated.DeckStatus;
import it.echoeswar.management.deck.enumerated.DeckType;
import it.echoeswar.management.deck.enumerated.StarterDeckCode;
import it.echoeswar.management.deck.payload.request.CreateDeckRequest;
import it.echoeswar.management.deck.payload.request.DeckCardRequest;
import it.echoeswar.management.deck.payload.request.UpdateDeckRequest;
import it.echoeswar.management.deck.payload.response.DeckResponse;
import it.echoeswar.management.deck.repository.DeckCardRepository;
import it.echoeswar.management.deck.repository.DeckFactionRepository;
import it.echoeswar.management.deck.repository.DeckRepository;
import it.echoeswar.management.deck.repository.DeckRuleRepository;
import it.echoeswar.management.security.userdetails.CustomUserDetails;
import it.echoeswar.management.user.entity.User;
import it.echoeswar.management.user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DeckServiceStarterDeckTest {

    private static final UUID USER_ID = UUID.fromString("00000000-0000-0000-0000-000000000012");
    private static final long DECK_ID = 44L;

    @Mock
    private DeckRepository deckRepository;
    @Mock
    private DeckRuleRepository deckRuleRepository;
    @Mock
    private DeckCardRepository deckCardRepository;
    @Mock
    private DeckFactionRepository deckFactionRepository;
    @Mock
    private UserCardRepository userCardRepository;
    @Mock
    private FactionRepository factionRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private CustomUserDetails userDetails;
    @Captor
    private ArgumentCaptor<Deck> deckCaptor;

    private DeckService deckService;
    private User user;

    @BeforeEach
    void setUp() {
        deckService = new DeckService(
                deckRepository,
                deckRuleRepository,
                deckCardRepository,
                deckFactionRepository,
                userCardRepository,
                factionRepository,
                userRepository
        );
        user = User.builder().id(USER_ID).username("deck-player").build();
        when(userDetails.getId()).thenReturn(USER_ID);
        when(userRepository.findByIdForUpdate(USER_ID)).thenReturn(Optional.of(user));
    }

    @Test
    void updateDeckRejectsStarterDeckBeforeItCanBeRenamedOrRecomposed() {
        Deck starter = starterDeck();
        when(deckRepository.findByIdAndUserIdAndDeletedAtIsNullAndStatusIn(
                eq(DECK_ID), eq(USER_ID), anyCollection()
        )).thenReturn(Optional.of(starter));

        assertThrows(
                ResourceConflictException.class,
                () -> deckService.updateDeck(
                        userDetails,
                        DECK_ID,
                        new UpdateDeckRequest("new name", List.of())
                )
        );

        assertEquals("varkhun", starter.getName());
        assertEquals(DeckStatus.READY, starter.getStatus());
        verify(deckCardRepository, never()).deleteAllByDeckId(anyLong());
    }

    @Test
    void deleteDeckRejectsStarterDeck() {
        Deck starter = starterDeck();
        when(deckRepository.findByIdAndUserIdAndDeletedAtIsNullAndStatusIn(
                eq(DECK_ID), eq(USER_ID), anyCollection()
        )).thenReturn(Optional.of(starter));

        assertThrows(ResourceConflictException.class, () -> deckService.deleteDeck(userDetails, DECK_ID));

        assertEquals(DeckStatus.READY, starter.getStatus());
        assertNull(starter.getDeletedAt());
    }

    @Test
    void customDeckCreationStillCreatesOnlyCustomDecks() {
        DeckRule rule = DeckRule.builder()
                .id(1L)
                .code("1.0")
                .exactCardCount(30)
                .maxTotalCost(98)
                .maxCopiesSameCard(3)
                .requiredFactionCount(2)
                .active(true)
                .build();
        Faction wisdom = faction((byte) 2, "Wisdom");
        Faction oblivion = faction((byte) 3, "Oblivion");
        List<UserCard> ownedCards = ownedCards(wisdom, oblivion);
        List<DeckCardRequest> cards = ownedCards.stream()
                .map(userCard -> new DeckCardRequest(userCard.getCard().getId(), 3))
                .toList();

        when(deckRepository.countByUserIdAndDeletedAtIsNullAndStatusInAndDeckType(
                eq(USER_ID), anyCollection(), eq(DeckType.CUSTOM)
        )).thenReturn(0L);
        when(deckRuleRepository.findDeckRuleByActiveTrue()).thenReturn(Optional.of(rule));
        when(factionRepository.findAllById(any())).thenReturn(List.of(wisdom, oblivion));
        when(userCardRepository.findAllByUserIdAndCardIdInForUpdate(eq(USER_ID), anyCollection()))
                .thenReturn(ownedCards);
        when(deckRepository.saveAndFlush(any(Deck.class))).thenAnswer(invocation -> {
            Deck savedDeck = invocation.getArgument(0);
            savedDeck.setId(DECK_ID);
            return savedDeck;
        });
        when(deckFactionRepository.saveAll(any())).thenAnswer(invocation -> invocation.getArgument(0));
        when(deckCardRepository.saveAll(any())).thenAnswer(invocation -> invocation.getArgument(0));

        DeckResponse response = deckService.createDeck(
                userDetails,
                new CreateDeckRequest("My custom deck", List.of((byte) 2, (byte) 3), cards)
        );

        assertEquals(DeckType.CUSTOM, response.deckType());
        assertNull(response.starterCode());
        assertEquals(30, response.totalCards());
        verify(deckRepository).saveAndFlush(deckCaptor.capture());
        assertEquals(DeckType.CUSTOM, deckCaptor.getValue().getDeckType());
        assertNull(deckCaptor.getValue().getStarterCode());
    }

    @Test
    void customDeckCanStillBeDeleted() {
        Deck custom = Deck.builder()
                .id(DECK_ID)
                .user(user)
                .deckRule(DeckRule.builder().id(1L).build())
                .name("custom")
                .status(DeckStatus.READY)
                .deckType(DeckType.CUSTOM)
                .build();
        when(deckRepository.findByIdAndUserIdAndDeletedAtIsNullAndStatusIn(
                eq(DECK_ID), eq(USER_ID), anyCollection()
        )).thenReturn(Optional.of(custom));

        deckService.deleteDeck(userDetails, DECK_ID);

        assertEquals(DeckStatus.DISABLED, custom.getStatus());
        assertNotNull(custom.getDeletedAt());
    }

    private Deck starterDeck() {
        return Deck.builder()
                .id(DECK_ID)
                .user(user)
                .deckRule(DeckRule.builder().id(1L).build())
                .name("varkhun")
                .status(DeckStatus.READY)
                .deckType(DeckType.STARTER)
                .starterCode(StarterDeckCode.VARKHUN)
                .build();
    }

    private List<UserCard> ownedCards(Faction wisdom, Faction oblivion) {
        List<UserCard> result = new ArrayList<>();
        for (long index = 1; index <= 10; index++) {
            Faction faction = index <= 5 ? wisdom : oblivion;
            Card card = Card.builder()
                    .id(index)
                    .code("CUSTOM_" + index)
                    .faction(faction)
                    .playCost((byte) 1)
                    .maxCopyDeck(3)
                    .active(true)
                    .build();
            result.add(UserCard.builder()
                    .id(new UserCardId(USER_ID, index))
                    .user(user)
                    .card(card)
                    .quantity(3)
                    .reservedQuantity(0)
                    .build());
        }
        return result;
    }

    private Faction faction(byte id, String name) {
        return Faction.builder()
                .id(id)
                .nameIt(name)
                .nameEn(name)
                .colorHex("#000000")
                .active(true)
                .build();
    }
}
