package it.echoeswar.management.game.service;

import it.echoeswar.management.catalog.entity.Card;
import it.echoeswar.management.catalog.entity.Faction;
import it.echoeswar.management.catalog.entity.School;
import it.echoeswar.management.deck.entity.Deck;
import it.echoeswar.management.deck.entity.DeckCard;
import it.echoeswar.management.deck.enumerated.DeckStatus;
import it.echoeswar.management.deck.enumerated.DeckType;
import it.echoeswar.management.deck.enumerated.StarterDeckCode;
import it.echoeswar.management.deck.repository.DeckCardRepository;
import it.echoeswar.management.deck.repository.DeckRepository;
import it.echoeswar.management.game.config.MatchmakingProperties;
import it.echoeswar.management.game.entity.MatchmakingRequest;
import it.echoeswar.management.game.entity.PlayerRating;
import it.echoeswar.management.game.enumerated.MatchmakingRequestStatus;
import it.echoeswar.management.game.matchmaking.ProgressiveMatchmakingPolicy;
import it.echoeswar.management.game.payload.response.MatchmakingRequestResponse;
import it.echoeswar.management.game.replay.MatchReplayAdapter;
import it.echoeswar.management.game.repository.GameRuleVersionRepository;
import it.echoeswar.management.game.repository.MatchRepository;
import it.echoeswar.management.game.repository.MatchmakingChallengeRepository;
import it.echoeswar.management.game.repository.MatchmakingSearchRepository;
import it.echoeswar.management.game.repository.PlayerRatingRepository;
import it.echoeswar.management.game.simulator.MatchExecutionService;
import it.echoeswar.management.game.snapshot.MatchInputSnapshotFactory;
import it.echoeswar.management.user.entity.User;
import it.echoeswar.management.user.enumerated.AccountStatus;
import it.echoeswar.management.user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MatchmakingServiceStarterDeckTest {

    private static final UUID USER_ID = UUID.fromString("00000000-0000-0000-0000-000000000013");
    private static final long DECK_ID = 51L;

    @Mock
    private MatchmakingSearchRepository matchmakingSearchRepository;
    @Mock
    private PlayerRatingRepository playerRatingRepository;
    @Mock
    private MatchmakingChallengeRepository challengeRepository;
    @Mock
    private MatchRepository matchRepository;
    @Mock
    private GameRuleVersionRepository gameRuleVersionRepository;
    @Mock
    private DeckRepository deckRepository;
    @Mock
    private DeckCardRepository deckCardRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private ProgressiveMatchmakingPolicy matchmakingPolicy;
    @Mock
    private MatchInputSnapshotFactory snapshotFactory;
    @Mock
    private MatchExecutionService matchExecutionService;
    @Mock
    private MatchReplayAdapter matchReplayAdapter;
    @Captor
    private ArgumentCaptor<MatchmakingRequest> searchCaptor;

    private MatchmakingService matchmakingService;

    @BeforeEach
    void setUp() {
        matchmakingService = new MatchmakingService(
                matchmakingSearchRepository,
                playerRatingRepository,
                challengeRepository,
                matchRepository,
                gameRuleVersionRepository,
                deckRepository,
                deckCardRepository,
                userRepository,
                new MatchmakingProperties(),
                matchmakingPolicy,
                snapshotFactory,
                matchExecutionService,
                matchReplayAdapter
        );
    }

    @Test
    void starterDeckCanEnterMatchmakingWithoutCollectionCopies() {
        User user = User.builder()
                .id(USER_ID)
                .username("starter-match-player")
                .accountStatus(AccountStatus.ACTIVE)
                .build();
        Deck starterDeck = Deck.builder()
                .id(DECK_ID)
                .user(user)
                .name("varkhun")
                .status(DeckStatus.READY)
                .deckType(DeckType.STARTER)
                .starterCode(StarterDeckCode.VARKHUN)
                .build();
        Card card = Card.builder()
                .id(7L)
                .code("OBL10")
                .active(true)
                .faction(Faction.builder().active(true).build())
                .school(School.builder().active(true).build())
                .build();
        DeckCard deckCard = DeckCard.builder().deck(starterDeck).card(card).quantity(1).build();

        when(userRepository.findByIdForUpdate(USER_ID)).thenReturn(Optional.of(user));
        when(matchmakingSearchRepository.existsByUser_IdAndStatus(
                USER_ID,
                MatchmakingRequestStatus.SEARCHING
        )).thenReturn(false);
        when(matchRepository.existsActiveMatchForUser(eq(USER_ID), anyCollection())).thenReturn(false);
        when(deckRepository.findById(DECK_ID)).thenReturn(Optional.of(starterDeck));
        when(deckRepository.findPlayableByIdAndUserIdForUpdate(
                DECK_ID,
                USER_ID,
                DeckStatus.READY
        )).thenReturn(Optional.of(starterDeck));
        when(deckCardRepository.findAllByDeckIdWithCardDetails(DECK_ID)).thenReturn(List.of(deckCard));
        when(playerRatingRepository.findById(USER_ID)).thenReturn(Optional.of(
                PlayerRating.builder().userId(USER_ID).user(user).mmr(1000).build()
        ));
        when(matchmakingSearchRepository.saveAndFlush(any(MatchmakingRequest.class))).thenAnswer(invocation -> {
            MatchmakingRequest search = invocation.getArgument(0);
            search.setId(99L);
            search.setCreatedAt(LocalDateTime.now());
            return search;
        });

        MatchmakingRequestResponse response = matchmakingService.createSearch(USER_ID, DECK_ID);

        assertEquals(99L, response.id());
        assertEquals(DECK_ID, response.deckId());
        assertEquals(MatchmakingRequestStatus.SEARCHING, response.status());
        assertNotNull(response.expiresAt());
        verify(matchmakingSearchRepository).saveAndFlush(searchCaptor.capture());
        assertEquals(starterDeck, searchCaptor.getValue().getDeck());
        assertEquals(DeckType.STARTER, searchCaptor.getValue().getDeck().getDeckType());
    }
}
