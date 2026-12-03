package it.echoeswar.management.game.service;

import it.echoeswar.management.common.exception.ResourceConflictException;
import it.echoeswar.management.common.exception.ResourceNotFoundException;
import it.echoeswar.management.deck.entity.Deck;
import it.echoeswar.management.deck.enumerated.DeckStatus;
import it.echoeswar.management.deck.repository.DeckCardRepository;
import it.echoeswar.management.deck.repository.DeckRepository;
import it.echoeswar.management.game.config.MatchmakingProperties;
import it.echoeswar.management.game.entity.Challenge;
import it.echoeswar.management.game.enumerated.ChallengeStatus;
import it.echoeswar.management.game.payload.request.CreateChallengeRequest;
import it.echoeswar.management.game.payload.response.ChallengeResponse;
import it.echoeswar.management.game.repository.GameRuleVersionRepository;
import it.echoeswar.management.game.repository.MatchRepository;
import it.echoeswar.management.game.repository.MatchmakingChallengeRepository;
import it.echoeswar.management.game.repository.PlayerRatingRepository;
import it.echoeswar.management.game.simulator.MatchExecutionService;
import it.echoeswar.management.game.snapshot.MatchInputSnapshotFactory;
import it.echoeswar.management.social.repository.FriendshipRepository;
import it.echoeswar.management.user.entity.User;
import it.echoeswar.management.user.enumerated.AccountStatus;
import it.echoeswar.management.user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ChallengeServiceTest {

    private static final UUID CHALLENGER_ID = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private static final UUID CHALLENGED_ID = UUID.fromString("00000000-0000-0000-0000-000000000002");

    @Mock private MatchmakingChallengeRepository challengeRepository;
    @Mock private FriendshipRepository friendshipRepository;
    @Mock private MatchRepository matchRepository;
    @Mock private GameRuleVersionRepository gameRuleVersionRepository;
    @Mock private DeckRepository deckRepository;
    @Mock private DeckCardRepository deckCardRepository;
    @Mock private PlayerRatingRepository playerRatingRepository;
    @Mock private UserRepository userRepository;
    @Mock private MatchInputSnapshotFactory snapshotFactory;
    @Mock private MatchExecutionService matchExecutionService;

    private ChallengeService challengeService;
    private MatchmakingProperties matchmakingProperties;

    @BeforeEach
    void setUp() {
        matchmakingProperties = new MatchmakingProperties();
        challengeService = new ChallengeService(
                challengeRepository,
                friendshipRepository,
                matchRepository,
                gameRuleVersionRepository,
                deckRepository,
                deckCardRepository,
                playerRatingRepository,
                userRepository,
                matchmakingProperties,
                snapshotFactory,
                matchExecutionService
        );
    }

    @Test
    void sendChallengeRejectsMissingRequestFields() {
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> challengeService.sendChallenge(CHALLENGER_ID, null)
        );

        assertEquals("Friend and deck are required.", exception.getMessage());
        verifyNoInteractions(userRepository);
    }

    @Test
    void sendChallengeRejectsSelfChallenge() {
        CreateChallengeRequest request = new CreateChallengeRequest(CHALLENGER_ID, 10L);

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> challengeService.sendChallenge(CHALLENGER_ID, request)
        );

        assertEquals("You cannot challenge yourself.", exception.getMessage());
        verifyNoInteractions(userRepository);
    }

    @Test
    void sendChallengeRejectsMissingChallenger() {
        CreateChallengeRequest request = new CreateChallengeRequest(CHALLENGED_ID, 10L);
        when(userRepository.findByIdForUpdate(CHALLENGER_ID)).thenReturn(Optional.empty());

        assertThrows(
                ResourceNotFoundException.class,
                () -> challengeService.sendChallenge(CHALLENGER_ID, request)
        );

        verify(userRepository, never()).findById(CHALLENGED_ID);
    }

    @Test
    void getReceivedChallengesReturnsMappedPendingChallenges() {
        Challenge challenge = pendingChallenge();
        when(challengeRepository.findAllReceivedByUserIdAndStatus(CHALLENGED_ID, ChallengeStatus.PENDING))
                .thenReturn(List.of(challenge));

        List<ChallengeResponse> response = challengeService.getReceivedChallenges(CHALLENGED_ID);

        assertEquals(1, response.size());
        assertEquals(88L, response.getFirst().id());
        assertEquals(ChallengeStatus.PENDING, response.getFirst().status());
        assertEquals(CHALLENGER_ID, response.getFirst().challengerUserId());
        assertEquals(CHALLENGED_ID, response.getFirst().challengedUserId());
    }

    @Test
    void getSentChallengesReturnsMappedPendingChallenges() {
        Challenge challenge = pendingChallenge();
        when(challengeRepository.findAllSentByUserIdAndStatus(CHALLENGER_ID, ChallengeStatus.PENDING))
                .thenReturn(List.of(challenge));

        List<ChallengeResponse> response = challengeService.getSentChallenges(CHALLENGER_ID);

        assertEquals(1, response.size());
        assertEquals(88L, response.getFirst().id());
        assertEquals(CHALLENGER_ID, response.getFirst().challengerUserId());
    }

    @Test
    void getChallengeRejectsNonParticipant() {
        UUID outsiderId = UUID.fromString("00000000-0000-0000-0000-000000000003");
        Challenge challenge = pendingChallenge();
        when(challengeRepository.findByIdWithDetails(88L)).thenReturn(Optional.of(challenge));

        assertThrows(
                AccessDeniedException.class,
                () -> challengeService.getChallenge(outsiderId, 88L)
        );

        verify(matchRepository, never()).findByChallenge_Id(any());
    }

    @Test
    void rejectChallengeRejectsWrongInvitedPlayer() {
        Challenge challenge = pendingChallenge();
        when(challengeRepository.findByIdForUpdateWithDetails(88L)).thenReturn(Optional.of(challenge));

        assertThrows(
                AccessDeniedException.class,
                () -> challengeService.rejectChallenge(CHALLENGER_ID, 88L)
        );

        assertEquals(ChallengeStatus.PENDING, challenge.getStatus());
    }

    @Test
    void rejectChallengeTransitionsPendingChallengeToRejected() {
        Challenge challenge = pendingChallenge();
        when(challengeRepository.findByIdForUpdateWithDetails(88L)).thenReturn(Optional.of(challenge));

        ChallengeResponse response = challengeService.rejectChallenge(CHALLENGED_ID, 88L);

        assertEquals(ChallengeStatus.REJECTED, challenge.getStatus());
        assertEquals(ChallengeStatus.REJECTED, response.status());
        assertEquals(challenge.getRejectedAt(), response.rejectedAt());
    }

    @Test
    void rejectChallengeRejectsNonPendingChallenge() {
        Challenge challenge = pendingChallenge();
        challenge.setStatus(ChallengeStatus.CANCELLED);
        when(challengeRepository.findByIdForUpdateWithDetails(88L)).thenReturn(Optional.of(challenge));

        assertThrows(
                ResourceConflictException.class,
                () -> challengeService.rejectChallenge(CHALLENGED_ID, 88L)
        );

        assertEquals(ChallengeStatus.CANCELLED, challenge.getStatus());
    }

    @Test
    void cancelChallengeTransitionsPendingChallengeToCancelled() {
        Challenge challenge = pendingChallenge();
        when(challengeRepository.findByIdForUpdateWithDetails(88L)).thenReturn(Optional.of(challenge));

        ChallengeResponse response = challengeService.cancelChallenge(CHALLENGER_ID, 88L);

        assertEquals(ChallengeStatus.CANCELLED, challenge.getStatus());
        assertEquals(ChallengeStatus.CANCELLED, response.status());
        assertEquals(challenge.getCancelledAt(), response.cancelledAt());
    }

    @Test
    void cancelChallengeRejectsWrongChallenger() {
        Challenge challenge = pendingChallenge();
        when(challengeRepository.findByIdForUpdateWithDetails(88L)).thenReturn(Optional.of(challenge));

        assertThrows(
                AccessDeniedException.class,
                () -> challengeService.cancelChallenge(CHALLENGED_ID, 88L)
        );

        assertEquals(ChallengeStatus.PENDING, challenge.getStatus());
    }

    @Test
    void lifecycleMethodsRejectInvalidChallengeId() {
        assertThrows(IllegalArgumentException.class,
                () -> challengeService.rejectChallenge(CHALLENGED_ID, 0L));
        assertThrows(IllegalArgumentException.class,
                () -> challengeService.cancelChallenge(CHALLENGER_ID, null));
        assertThrows(IllegalArgumentException.class,
                () -> challengeService.getChallenge(CHALLENGER_ID, -1L));

        verifyNoInteractions(challengeRepository);
    }

    private Challenge pendingChallenge() {
        User challenger = activeUser(CHALLENGER_ID, "challenger");
        User challenged = activeUser(CHALLENGED_ID, "challenged");
        Deck challengerDeck = Deck.builder()
                .id(10L)
                .user(challenger)
                .name("Challenger deck")
                .status(DeckStatus.READY)
                .build();

        Challenge challenge = Challenge.builder()
                .id(88L)
                .challengerUser(challenger)
                .challengedUser(challenged)
                .challengerDeck(challengerDeck)
                .status(ChallengeStatus.PENDING)
                .build();
        challenge.setCreatedAt(LocalDateTime.of(2026, 12, 3, 12, 0));
        return challenge;
    }

    private User activeUser(UUID id, String username) {
        return User.builder()
                .id(id)
                .username(username)
                .accountStatus(AccountStatus.ACTIVE)
                .build();
    }
}
