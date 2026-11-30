package it.echoeswar.management.deck.service;

import it.echoeswar.management.catalog.entity.Card;
import it.echoeswar.management.catalog.entity.Faction;
import it.echoeswar.management.catalog.entity.School;
import it.echoeswar.management.catalog.entity.Tier;
import it.echoeswar.management.catalog.enumerated.SchoolCode;
import it.echoeswar.management.catalog.enumerated.TierCode;
import it.echoeswar.management.common.exception.ResourceConflictException;
import it.echoeswar.management.deck.entity.Deck;
import it.echoeswar.management.deck.entity.DeckCard;
import it.echoeswar.management.deck.entity.DeckFaction;
import it.echoeswar.management.deck.entity.DeckRule;
import it.echoeswar.management.deck.enumerated.DeckStatus;
import it.echoeswar.management.deck.enumerated.DeckType;
import it.echoeswar.management.deck.enumerated.StarterDeckCode;
import it.echoeswar.management.deck.payload.response.DeckDetailResponse;
import it.echoeswar.management.deck.repository.DeckCardRepository;
import it.echoeswar.management.deck.repository.DeckFactionRepository;
import it.echoeswar.management.deck.repository.DeckRepository;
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

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Unit tests for the one-time starter selection boundary. The template data is represented as
 * normal Deck/DeckCard/DeckFaction rows, just as it is after the Flyway seed.
 */
@ExtendWith(MockitoExtension.class)
class StarterDeckServiceTest {

    private static final UUID USER_ID = UUID.fromString("00000000-0000-0000-0000-000000000011");

    private static final Map<String, Integer> VARKHUN = Map.ofEntries(
            Map.entry("OBL10", 1), Map.entry("DOM05", 2), Map.entry("DOM10", 3),
            Map.entry("OBL06", 1), Map.entry("OBL07", 3), Map.entry("DOM01", 1),
            Map.entry("DOM02", 3), Map.entry("DOM04", 1), Map.entry("DOM09", 2),
            Map.entry("DOM11", 3), Map.entry("OBL02", 3), Map.entry("OBL03", 2),
            Map.entry("OBL05", 2), Map.entry("OBL09", 3)
    );

    private static final Map<String, Integer> AETHYRA = Map.ofEntries(
            Map.entry("OBL10", 1), Map.entry("SAP02", 3), Map.entry("SAP10", 3),
            Map.entry("OBL07", 3), Map.entry("SAP01", 2), Map.entry("SAP04", 3),
            Map.entry("SAP06", 1), Map.entry("SAP12", 3), Map.entry("OBL01", 3),
            Map.entry("OBL02", 2), Map.entry("OBL03", 2), Map.entry("OBL04", 2),
            Map.entry("OBL05", 2)
    );

    private static final Map<String, Integer> NYXARIS = Map.ofEntries(
            Map.entry("OBL10", 1), Map.entry("ING04", 1), Map.entry("ING06", 2),
            Map.entry("ING08", 2), Map.entry("ING10", 1), Map.entry("OBL06", 1),
            Map.entry("OBL07", 1), Map.entry("OBL08", 1), Map.entry("ING01", 2),
            Map.entry("ING02", 3), Map.entry("ING03", 3), Map.entry("ING05", 1),
            Map.entry("OBL01", 2), Map.entry("OBL03", 2), Map.entry("OBL04", 2),
            Map.entry("OBL05", 3), Map.entry("OBL09", 2)
    );

    @Mock
    private DeckRepository deckRepository;
    @Mock
    private DeckCardRepository deckCardRepository;
    @Mock
    private DeckFactionRepository deckFactionRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private CustomUserDetails userDetails;
    @Captor
    private ArgumentCaptor<Deck> deckCaptor;
    @Captor
    private ArgumentCaptor<Iterable<DeckCard>> deckCardsCaptor;

    private StarterDeckService starterDeckService;
    private User user;

    @BeforeEach
    void setUp() {
        starterDeckService = new StarterDeckService(
                deckRepository,
                deckCardRepository,
                deckFactionRepository,
                userRepository
        );
        user = User.builder().id(USER_ID).username("starter-player").build();
        when(userDetails.getId()).thenReturn(USER_ID);
        when(userRepository.findByIdForUpdate(USER_ID)).thenReturn(Optional.of(user));
        when(deckRepository.existsByUserIdAndDeckType(USER_ID, DeckType.STARTER)).thenReturn(false);
    }

    @Test
    void selectsVarkhunWithItsExactPersistedComposition() {
        assertStarterSelection(StarterDeckCode.VARKHUN, VARKHUN);
    }

    @Test
    void selectsAethyraWithItsExactPersistedComposition() {
        assertStarterSelection(StarterDeckCode.AETHYRA, AETHYRA);
    }

    @Test
    void selectsNyxarisWithItsExactPersistedComposition() {
        assertStarterSelection(StarterDeckCode.NYXARIS, NYXARIS);
    }

    @Test
    void rejectsASecondStarterSelectionBeforeLoadingAnotherTemplate() {
        when(deckRepository.existsByUserIdAndDeckType(USER_ID, DeckType.STARTER)).thenReturn(true);

        ResourceConflictException exception = assertThrows(
                ResourceConflictException.class,
                () -> starterDeckService.selectStarterDeck(userDetails, StarterDeckCode.AETHYRA)
        );

        assertTrue(exception.getMessage().contains("already"));
        verify(deckRepository, never()).findByUserIsNullAndDeckTypeAndStarterCodeAndDeletedAtIsNull(
                any(), any()
        );
        verify(deckRepository, never()).saveAndFlush(any(Deck.class));
    }

    private void assertStarterSelection(StarterDeckCode code, Map<String, Integer> expectedComposition) {
        arrangeTemplate(code, expectedComposition);
        when(deckRepository.saveAndFlush(any(Deck.class))).thenAnswer(invocation -> {
            Deck deck = invocation.getArgument(0);
            deck.setId(900L);
            return deck;
        });
        when(deckFactionRepository.saveAll(any())).thenAnswer(invocation -> invocation.getArgument(0));
        when(deckCardRepository.saveAll(any())).thenAnswer(invocation -> invocation.getArgument(0));

        DeckDetailResponse response = starterDeckService.selectStarterDeck(userDetails, code);

        assertEquals(900L, response.id());
        assertEquals(DeckType.STARTER, response.deckType());
        assertEquals(code, response.starterCode());
        assertEquals(30, response.totalCards());
        assertEquals(expectedComposition, quantitiesFromResponse(response));

        verify(deckRepository).saveAndFlush(deckCaptor.capture());
        assertEquals(user, deckCaptor.getValue().getUser());
        assertEquals(DeckType.STARTER, deckCaptor.getValue().getDeckType());
        assertEquals(code, deckCaptor.getValue().getStarterCode());
        assertEquals(DeckStatus.READY, deckCaptor.getValue().getStatus());

        verify(deckCardRepository).saveAll(deckCardsCaptor.capture());
        assertEquals(expectedComposition, quantitiesFromDeckCards(deckCardsCaptor.getValue()));
        assertEquals(30, quantitiesFromDeckCards(deckCardsCaptor.getValue()).values().stream()
                .mapToInt(Integer::intValue)
                .sum());
    }

    private void arrangeTemplate(StarterDeckCode code, Map<String, Integer> composition) {
        DeckRule rule = DeckRule.builder()
                .id(1L)
                .code("1.0")
                .exactCardCount(30)
                .maxTotalCost(98)
                .maxCopiesSameCard(3)
                .requiredFactionCount(2)
                .active(true)
                .build();
        Deck template = Deck.builder()
                .id(100L + code.ordinal())
                .deckRule(rule)
                .name(code.name().toLowerCase())
                .status(DeckStatus.READY)
                .deckType(DeckType.STARTER)
                .starterCode(code)
                .build();
        List<DeckCard> templateCards = composition.entrySet().stream()
                .map(entry -> DeckCard.builder()
                        .deck(template)
                        .card(card(entry.getKey()))
                        .quantity(entry.getValue())
                        .build())
                .toList();
        List<DeckFaction> templateFactions = switch (code) {
            case VARKHUN -> List.of(
                    DeckFaction.builder().deck(template).faction(faction((byte) 1, "Dominion")).build(),
                    DeckFaction.builder().deck(template).faction(faction((byte) 3, "Oblivion")).build()
            );
            case NYXARIS -> List.of(
                    DeckFaction.builder().deck(template).faction(faction((byte) 4, "Deception")).build(),
                    DeckFaction.builder().deck(template).faction(faction((byte) 3, "Oblivion")).build()
            );
            case AETHYRA -> List.of(
                    DeckFaction.builder().deck(template).faction(faction((byte) 2, "Wisdom")).build(),
                    DeckFaction.builder().deck(template).faction(faction((byte) 3, "Oblivion")).build()
            );
        };

        when(deckRepository.findByUserIsNullAndDeckTypeAndStarterCodeAndDeletedAtIsNull(
                DeckType.STARTER,
                code
        )).thenReturn(Optional.of(template));
        when(deckCardRepository.findAllByDeckIdWithCardDetails(template.getId())).thenReturn(templateCards);
        when(deckFactionRepository.findAllByDeckIdOrderByFactionId(template.getId())).thenReturn(templateFactions);
    }

    private Map<String, Integer> quantitiesFromResponse(DeckDetailResponse response) {
        Map<String, Integer> quantities = new LinkedHashMap<>();
        response.cards().forEach(card -> quantities.put(card.code(), card.quantity()));
        return quantities;
    }

    private Map<String, Integer> quantitiesFromDeckCards(Iterable<DeckCard> cards) {
        Map<String, Integer> quantities = new LinkedHashMap<>();
        cards.forEach(deckCard -> quantities.put(deckCard.getCard().getCode(), deckCard.getQuantity()));
        return quantities;
    }

    private Card card(String code) {
        boolean deception = code.startsWith("ING");
        Faction faction = deception ? faction((byte) 4, "Deception") : faction((byte) 3, "Oblivion");
        if (code.startsWith("SAP")) {
            faction = faction((byte) 2, "Wisdom");
        } else if (code.startsWith("DOM")) {
            faction = faction((byte) 1, "Dominion");
        }
        Tier tier = Tier.builder()
                .id((byte) 1)
                .code(TierCode.COMMON)
                .nameIt("Comune")
                .nameEn("Common")
                .level(1)
                .imageUrl("https://example.test/frame.png")
                .active(true)
                .build();
        return Card.builder()
                .id((long) Math.abs(code.hashCode()))
                .code(code)
                .nameIt(code)
                .nameEn(code)
                .attack((byte) 1)
                .defense((byte) 1)
                .playCost((byte) 1)
                .faction(faction)
                .school(School.builder()
                        .id((byte) 1)
                        .code(SchoolCode.MAGE)
                        .nameIt("Mago")
                        .nameEn("Mage")
                        .active(true)
                        .build())
                .tier(tier)
                .active(true)
                .build();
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
