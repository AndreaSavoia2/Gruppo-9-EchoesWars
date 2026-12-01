package it.echoeswar.management.game.service;

import it.echoeswar.management.common.exception.ResourceConflictException;
import it.echoeswar.management.common.exception.ResourceNotFoundException;
import it.echoeswar.management.deck.entity.Deck;
import it.echoeswar.management.deck.entity.DeckCard;
import it.echoeswar.management.deck.enumerated.DeckStatus;
import it.echoeswar.management.deck.repository.DeckCardRepository;
import it.echoeswar.management.deck.repository.DeckRepository;
import it.echoeswar.management.game.config.MatchmakingProperties;
import it.echoeswar.management.game.entity.Challenge;
import it.echoeswar.management.game.entity.GameRuleVersion;
import it.echoeswar.management.game.entity.Match;
import it.echoeswar.management.game.entity.PlayerRating;
import it.echoeswar.management.game.enumerated.ChallengeStatus;
import it.echoeswar.management.game.enumerated.MatchStatus;
import it.echoeswar.management.game.payload.request.AcceptChallengeRequest;
import it.echoeswar.management.game.payload.request.CreateChallengeRequest;
import it.echoeswar.management.game.payload.response.ChallengeResponse;
import it.echoeswar.management.game.repository.GameRuleVersionRepository;
import it.echoeswar.management.game.repository.MatchRepository;
import it.echoeswar.management.game.repository.MatchmakingChallengeRepository;
import it.echoeswar.management.game.repository.PlayerRatingRepository;
import it.echoeswar.management.game.simulator.MatchExecutionService;
import it.echoeswar.management.game.snapshot.MatchInputSnapshotFactory;
import it.echoeswar.management.security.userdetails.CustomUserDetails;
import it.echoeswar.management.social.entity.Friendship;
import it.echoeswar.management.social.enumerated.FriendshipStatus;
import it.echoeswar.management.social.repository.FriendshipRepository;
import it.echoeswar.management.user.entity.User;
import it.echoeswar.management.user.enumerated.AccountStatus;
import it.echoeswar.management.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.time.LocalDateTime;
import java.util.EnumSet;
import java.util.List;
import java.util.UUID;

/**
 * Manages direct challenges between friends and starts the normal match execution flow after the
 * invited player has selected a deck.
 *
 * <p>The direct flow is deliberately split into two transactions: {@link #sendChallenge} stores
 * the challenger and the pending invitation, while {@link #acceptChallenge} locks the invitation,
 * validates the second deck, persists the immutable engine snapshot, creates the pending match,
 * and schedules execution only after the transaction commits. This is the same snapshot → engine
 * → result pipeline used by automatic matchmaking.</p>
 */
@Service
@RequiredArgsConstructor
public class ChallengeService {

    private static final EnumSet<MatchStatus> ACTIVE_MATCH_STATUSES = EnumSet.of(
            MatchStatus.PENDING,
            MatchStatus.RUNNING
    );

    private final MatchmakingChallengeRepository challengeRepository;
    private final FriendshipRepository friendshipRepository;
    private final MatchRepository matchRepository;
    private final GameRuleVersionRepository gameRuleVersionRepository;
    private final DeckRepository deckRepository;
    private final DeckCardRepository deckCardRepository;
    private final PlayerRatingRepository playerRatingRepository;
    private final UserRepository userRepository;
    private final MatchmakingProperties matchmakingProperties;
    private final MatchInputSnapshotFactory snapshotFactory;
    private final MatchExecutionService matchExecutionService;

    /**
     * Sends a pending challenge to an accepted friend.
     *
     * <p>The challenger row is locked before the friendship and active-match checks. The lock
     * makes challenge creation serialize with concurrent actions that could make the player's
     * state invalid.</p>
     *
     * @param challengerUserId authenticated challenger identifier
     * @param request friend and ready-deck selected by the challenger
     * @return the newly created pending challenge
     */
    @Transactional
    public ChallengeResponse sendChallenge(UUID challengerUserId, CreateChallengeRequest request) {
        requireUserId(challengerUserId);
        if (request == null || request.challengedUserId() == null || request.deckId() == null) {
            throw new IllegalArgumentException("Friend and deck are required.");
        }
        if (challengerUserId.equals(request.challengedUserId())) {
            throw new IllegalArgumentException("You cannot challenge yourself.");
        }

        // Lock the sender first so concurrent requests cannot create conflicting challenges or matches.
        User challenger = userRepository.findByIdForUpdate(challengerUserId)
                .orElseThrow(() -> new ResourceNotFoundException("User", "id", challengerUserId));
        ensureActiveUser(challenger);

        User challenged = userRepository.findById(request.challengedUserId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "User", "id", request.challengedUserId()));
        ensureActiveUser(challenged);

        // The friendship row lock also serializes this check with a simultaneous friendship removal.
        findAcceptedFriendship(challengerUserId, challenged.getId());

        if (hasPendingChallenge(challengerUserId, challenged.getId())) {
            throw new ResourceConflictException(
                    "A pending challenge already exists between these players."
            );
        }
        if (matchRepository.existsActiveMatchForUser(challengerUserId, ACTIVE_MATCH_STATUSES)) {
            throw new ResourceConflictException("The challenger already has a match in progress.");
        }

        // Validate the selected deck and its cards before making the invitation visible.
        Deck challengerDeck = findPlayableDeckForUser(challengerUserId, request.deckId());
        List<DeckCard> challengerDeckCards = deckCardRepository
                .findAllByDeckIdWithCardDetails(challengerDeck.getId());
        validateDeckCards(challengerDeckCards);

        // Capture the active rules version now; acceptance will use this same version.
        GameRuleVersion rulesVersion = gameRuleVersionRepository.findFirstByActiveTrueOrderByIdDesc()
                .orElseThrow(() -> new ResourceConflictException(
                        "No active game rules version is available."
                ));

        ensurePlayerRating(challenger);

        // The invitation remains pending until the recipient chooses their own deck.
        Challenge challenge = challengeRepository.saveAndFlush(Challenge.builder()
                .challengerUser(challenger)
                .challengedUser(challenged)
                .challengerDeck(challengerDeck)
                .rulesVersion(rulesVersion)
                .status(ChallengeStatus.PENDING)
                .build());

        return toResponse(challenge, null);
    }

    /**
     * Returns pending challenges received by the authenticated player.
     *
     * @param userId authenticated invited-player identifier
     * @return pending invitations, newest first
     */
    @Transactional(readOnly = true)
    public List<ChallengeResponse> getReceivedChallenges(UUID userId) {
        requireUserId(userId);
        return challengeRepository.findAllReceivedByUserIdAndStatus(userId, ChallengeStatus.PENDING)
                .stream()
                .map(challenge -> toResponse(challenge, null))
                .toList();
    }

    /**
     * Returns pending challenges sent by the authenticated player.
     *
     * @param userId authenticated challenger identifier
     * @return pending invitations, newest first
     */
    @Transactional(readOnly = true)
    public List<ChallengeResponse> getSentChallenges(UUID userId) {
        requireUserId(userId);
        return challengeRepository.findAllSentByUserIdAndStatus(userId, ChallengeStatus.PENDING)
                .stream()
                .map(challenge -> toResponse(challenge, null))
                .toList();
    }

    /**
     * Returns a challenge only to one of its two players.
     *
     * @param userId authenticated participant identifier
     * @param challengeId challenge identifier
     * @return challenge details
     */
    @Transactional(readOnly = true)
    public ChallengeResponse getChallenge(UUID userId, Long challengeId) {
        requirePositiveId(challengeId, "challenge");
        Challenge challenge = challengeRepository.findByIdWithDetails(challengeId)
                .orElseThrow(() -> new ResourceNotFoundException("Challenge", "id", challengeId));
        ensureParticipant(challenge, userId);
        return toResponse(challenge, null);
    }

    /**
     * Accepts a pending challenge and starts the same asynchronous match flow used by matchmaking.
     *
     * <p>The challenge row is locked so only one acceptance/rejection/cancellation can win. The
     * service then rechecks friendship, account state, active matches, both decks, and all card
     * definitions. It persists the accepted challenge before creating its snapshot because the
     * snapshot includes the database identifier. Finally it creates a pending match and registers
     * the worker only for the after-commit phase.</p>
     *
     * @param challengedUserId authenticated invited-player identifier
     * @param challengeId challenge identifier
     * @param request ready deck selected by the invited player
     * @return accepted challenge with the generated match identifier
     */
    @Transactional
    public ChallengeResponse acceptChallenge(
            UUID challengedUserId,
            Long challengeId,
            AcceptChallengeRequest request
    ) {
        requirePositiveId(challengeId, "challenge");
        if (request == null || request.deckId() == null) {
            throw new IllegalArgumentException("The deck identifier is required.");
        }

        // Lock the invitation first: two concurrent responses must not create two matches.
        Challenge challenge = challengeRepository.findByIdForUpdateWithDetails(challengeId)
                .orElseThrow(() -> new ResourceNotFoundException("Challenge", "id", challengeId));
        if (!challenge.getChallengedUser().getId().equals(challengedUserId)) {
            throw new AccessDeniedException("Only the invited player can accept this challenge.");
        }
        if (challenge.getStatus() != ChallengeStatus.PENDING) {
            throw new ResourceConflictException("The challenge is no longer pending.");
        }

        // Revalidate the relationship and both accounts at acceptance time.
        findAcceptedFriendship(
                challenge.getChallengerUser().getId(),
                challenge.getChallengedUser().getId()
        );
        ensureActiveUser(challenge.getChallengerUser());
        ensureActiveUser(challenge.getChallengedUser());

        if (matchRepository.existsActiveMatchForUser(
                challenge.getChallengerUser().getId(),
                ACTIVE_MATCH_STATUSES
        ) || matchRepository.existsActiveMatchForUser(
                challenge.getChallengedUser().getId(),
                ACTIVE_MATCH_STATUSES
        )) {
            throw new ResourceConflictException("One of the players already has a match in progress.");
        }

        // Reload both decks under a lock so a deck cannot change while the snapshot is built.
        Deck challengerDeck = findPlayableDeckForMatch(challenge.getChallengerDeck());
        Deck challengedDeck = findPlayableDeckForUser(challengedUserId, request.deckId());

        List<DeckCard> challengerDeckCards = deckCardRepository
                .findAllByDeckIdWithCardDetails(challengerDeck.getId());
        List<DeckCard> challengedDeckCards = deckCardRepository
                .findAllByDeckIdWithCardDetails(challengedDeck.getId());
        validateDeckCards(challengerDeckCards);
        validateDeckCards(challengedDeckCards);

        ensurePlayerRating(challenge.getChallengerUser());
        ensurePlayerRating(challenge.getChallengedUser());

        // Store both choices and the accepted state before generating the immutable input.
        LocalDateTime acceptedAt = LocalDateTime.now();
        challenge.setChallengerDeck(challengerDeck);
        challenge.setChallengedDeck(challengedDeck);
        challenge.setStatus(ChallengeStatus.ACCEPTED);
        challenge.setAcceptedAt(acceptedAt);
        Challenge savedChallenge = challengeRepository.saveAndFlush(challenge);

        // The snapshot freezes rules, card definitions, decks, and the random seed for the engine.
        savedChallenge.initializeInputSnapshot(snapshotFactory.createSnapshot(
                savedChallenge,
                challengerDeckCards,
                challengedDeckCards
        ));
        challengeRepository.saveAndFlush(savedChallenge);

        // The match is visible as PENDING; execution is deferred until the transaction commits.
        Match match = matchRepository.saveAndFlush(Match.builder()
                .challenge(savedChallenge)
                .status(MatchStatus.PENDING)
                .build());

        executeAfterCommit(match.getId());
        return toResponse(savedChallenge, match.getId());
    }

    /**
     * Rejects a pending challenge as the invited player.
     *
     * @param userId authenticated invited-player identifier
     * @param challengeId challenge identifier
     * @return the rejected challenge
     */
    @Transactional
    public ChallengeResponse rejectChallenge(UUID userId, Long challengeId) {
        Challenge challenge = lockChallenge(challengeId);
        if (!challenge.getChallengedUser().getId().equals(userId)) {
            throw new AccessDeniedException("Only the invited player can reject this challenge.");
        }
        ensurePending(challenge);

        challenge.setStatus(ChallengeStatus.REJECTED);
        challenge.setRejectedAt(LocalDateTime.now());
        return toResponse(challenge, null);
    }

    /**
     * Cancels a pending challenge as the player who sent it.
     *
     * @param userId authenticated challenger identifier
     * @param challengeId challenge identifier
     * @return the cancelled challenge
     */
    @Transactional
    public ChallengeResponse cancelChallenge(UUID userId, Long challengeId) {
        Challenge challenge = lockChallenge(challengeId);
        if (!challenge.getChallengerUser().getId().equals(userId)) {
            throw new AccessDeniedException("Only the challenger can cancel this challenge.");
        }
        ensurePending(challenge);

        challenge.setStatus(ChallengeStatus.CANCELLED);
        challenge.setCancelledAt(LocalDateTime.now());
        return toResponse(challenge, null);
    }

    /** Loads a challenge with a pessimistic lock before changing its lifecycle state. */
    private Challenge lockChallenge(Long challengeId) {
        requirePositiveId(challengeId, "challenge");
        return challengeRepository.findByIdForUpdateWithDetails(challengeId)
                .orElseThrow(() -> new ResourceNotFoundException("Challenge", "id", challengeId));
    }

    /** Ensures that a one-time pending transition cannot be repeated. */
    private void ensurePending(Challenge challenge) {
        if (challenge.getStatus() != ChallengeStatus.PENDING) {
            throw new ResourceConflictException("The challenge is no longer pending.");
        }
    }

    /** Checks both challenge directions because the database stores a directed relationship. */
    private boolean hasPendingChallenge(UUID firstUserId, UUID secondUserId) {
        return challengeRepository.existsByChallengerUser_IdAndChallengedUser_IdAndStatus(
                firstUserId,
                secondUserId,
                ChallengeStatus.PENDING
        ) || challengeRepository.existsByChallengerUser_IdAndChallengedUser_IdAndStatus(
                secondUserId,
                firstUserId,
                ChallengeStatus.PENDING
        );
    }

    /** Loads the canonical accepted friendship row while holding its update lock. */
    private Friendship findAcceptedFriendship(UUID firstUserId, UUID secondUserId) {
        UUID canonicalFirst = firstUserId.toString().compareTo(secondUserId.toString()) < 0
                ? firstUserId
                : secondUserId;
        UUID canonicalSecond = canonicalFirst.equals(firstUserId) ? secondUserId : firstUserId;

        return friendshipRepository.findByFirstUserIdAndSecondUserIdAndStatusForUpdate(
                        canonicalFirst,
                        canonicalSecond,
                        FriendshipStatus.ACCEPTED
                )
                .orElseThrow(() -> new ResourceConflictException(
                        "The selected player is not in your friends list."
                ));
    }

    /** Validates ownership and READY status before locking the selected deck for use. */
    private Deck findPlayableDeckForUser(UUID userId, Long deckId) {
        Deck existingDeck = deckRepository.findById(deckId)
                .orElseThrow(() -> new ResourceNotFoundException("Deck", "id", deckId));
        if (existingDeck.getUser() == null
                || existingDeck.getUser().getId() == null
                || !existingDeck.getUser().getId().equals(userId)) {
            throw new AccessDeniedException("You are not authorized to use this deck.");
        }
        if (existingDeck.getDeletedAt() != null || existingDeck.getStatus() != DeckStatus.READY) {
            throw new ResourceConflictException("The selected deck is not valid for a match.");
        }

        return deckRepository.findPlayableByIdAndUserIdForUpdate(deckId, userId, DeckStatus.READY)
                .orElseThrow(() -> new ResourceConflictException("The selected deck is not valid for a match."));
    }

    /** Revalidates a deck already stored on a challenge during acceptance. */
    private Deck findPlayableDeckForMatch(Deck deck) {
        if (deck == null || deck.getId() == null || deck.getUser() == null || deck.getUser().getId() == null) {
            throw new ResourceConflictException("The challenger's deck is no longer valid.");
        }
        return deckRepository.findPlayableByIdAndUserIdForUpdate(
                        deck.getId(),
                        deck.getUser().getId(),
                        DeckStatus.READY
                )
                .orElseThrow(() -> new ResourceConflictException(
                        "The challenger's deck is no longer valid."
                ));
    }

    /** Ensures every card referenced by a match deck is present and currently usable. */
    private void validateDeckCards(List<DeckCard> deckCards) {
        if (deckCards == null || deckCards.isEmpty()
                || deckCards.stream().anyMatch(deckCard ->
                deckCard.getQuantity() <= 0
                        || deckCard.getCard() == null
                        || !deckCard.getCard().isActive()
                        || deckCard.getCard().getFaction() == null
                        || !deckCard.getCard().getFaction().isActive()
                        || deckCard.getCard().getSchool() == null
                        || !deckCard.getCard().getSchool().isActive())) {
            throw new ResourceConflictException("The selected deck is not valid for a match.");
        }
    }

    /** Creates the internal rating row lazily when a player enters the game flow. */
    private void ensurePlayerRating(User user) {
        UUID userId = user.getId();
        playerRatingRepository.findById(userId).orElseGet(() -> playerRatingRepository.save(
                PlayerRating.builder()
                        .userId(userId)
                        .user(user)
                        .mmr(matchmakingProperties.getInitialMmr())
                        .build()
        ));
    }

    /** Rejects deleted or disabled accounts before they can participate in a match. */
    private void ensureActiveUser(User user) {
        if (user.getAccountStatus() != AccountStatus.ACTIVE || user.getDeletedAt() != null) {
            throw new AccessDeniedException("This account cannot participate in a match.");
        }
    }

    /** Applies participant authorization to challenge detail reads. */
    private void ensureParticipant(Challenge challenge, UUID userId) {
        if (userId == null
                || (!challenge.getChallengerUser().getId().equals(userId)
                && !challenge.getChallengedUser().getId().equals(userId))) {
            throw new AccessDeniedException("You are not authorized to access this challenge.");
        }
    }

    /** Starts execution only after the match and snapshot are durable in the database. */
    private void executeAfterCommit(Long matchId) {
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            // This branch is useful for direct service callers; Spring transactions always use
            // the after-commit branch below.
            matchExecutionService.executeAsync(matchId);
            return;
        }

        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                matchExecutionService.executeAsync(matchId);
            }
        });
    }

    private ChallengeResponse toResponse(Challenge challenge, Long knownMatchId) {
        Long matchId = knownMatchId;
        if (matchId == null && challenge.getId() != null) {
            matchId = matchRepository.findByChallenge_Id(challenge.getId())
                    .map(Match::getId)
                    .orElse(null);
        }

        return new ChallengeResponse(
                challenge.getId(),
                challenge.getChallengerUser().getId(),
                challenge.getChallengerUser().getUsername(),
                challenge.getChallengedUser().getId(),
                challenge.getChallengedUser().getUsername(),
                challenge.getChallengerDeck().getId(),
                challenge.getChallengedDeck() == null ? null : challenge.getChallengedDeck().getId(),
                challenge.getStatus(),
                matchId,
                challenge.getCreatedAt(),
                challenge.getAcceptedAt(),
                challenge.getRejectedAt(),
                challenge.getCancelledAt(),
                challenge.getExpiresAt()
        );
    }

    private void requireUserId(UUID userId) {
        if (userId == null) {
            throw new IllegalArgumentException("The user identifier is required.");
        }
    }

    private void requirePositiveId(Long id, String resource) {
        if (id == null || id <= 0) {
            throw new IllegalArgumentException("The " + resource + " identifier must be positive.");
        }
    }
}
