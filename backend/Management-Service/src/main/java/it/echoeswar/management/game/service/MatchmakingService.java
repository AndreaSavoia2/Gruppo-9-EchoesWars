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
import it.echoeswar.management.game.entity.MatchmakingRequest;
import it.echoeswar.management.game.entity.PlayerRating;
import it.echoeswar.management.game.enumerated.ChallengeStatus;
import it.echoeswar.management.game.enumerated.MatchmakingRequestStatus;
import it.echoeswar.management.game.enumerated.MatchOutcome;
import it.echoeswar.management.game.enumerated.MatchResult;
import it.echoeswar.management.game.enumerated.MatchStatus;
import it.echoeswar.management.game.matchmaking.ProgressiveMatchmakingPolicy;
import it.echoeswar.management.game.payload.response.MatchResponse;
import it.echoeswar.management.game.payload.response.MatchSummaryResponse;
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
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Manages the queue, matching, and HTTP reads for automatic matchmaking.
 *
 * <p>A search captures the player, ready deck, MMR, and expiration deadline in one transaction.
 * The scheduler then acquires a cross-instance queue lock, expires stale requests, chooses the
 * oldest valid request, evaluates reciprocal MMR compatibility, locks a candidate, and creates a
 * challenge, immutable snapshot, and pending match. The worker starts only after that transaction
 * commits, so automatic matchmaking and friend challenges converge on the same engine flow.</p>
 */
@Service
@RequiredArgsConstructor
public class MatchmakingService {

    private static final EnumSet<MatchStatus> ACTIVE_MATCH_STATUSES = EnumSet.of(
            MatchStatus.PENDING,
            MatchStatus.RUNNING
    );

    private static final List<MatchmakingRequestStatus> CURRENT_SEARCH_STATUSES = List.of(
            MatchmakingRequestStatus.SEARCHING,
            MatchmakingRequestStatus.MATCHED
    );

    private final MatchmakingSearchRepository matchmakingSearchRepository;
    private final PlayerRatingRepository playerRatingRepository;
    private final MatchmakingChallengeRepository challengeRepository;
    private final MatchRepository matchRepository;
    private final GameRuleVersionRepository gameRuleVersionRepository;
    private final DeckRepository deckRepository;
    private final DeckCardRepository deckCardRepository;
    private final UserRepository userRepository;
    private final MatchmakingProperties matchmakingProperties;
    private final ProgressiveMatchmakingPolicy matchmakingPolicy;
    private final MatchInputSnapshotFactory snapshotFactory;
    private final MatchExecutionService matchExecutionService;
    private final MatchReplayAdapter matchReplayAdapter;

    /**
     * Adds a player to the queue with their rating captured at the time of entry.
     *
     * @param userId authenticated player identifier
     * @param deckId ready deck selected for the search
     * @return the persisted queue request
     */
    @Transactional
    public MatchmakingRequestResponse createSearch(UUID userId, Long deckId) {
        if (userId == null || deckId == null || deckId <= 0) {
            throw new IllegalArgumentException("User and deck are required.");
        }

        // Lock the player row before checking searches and active matches.
        User user = userRepository.findByIdForUpdate(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", "id", userId));
        ensureActiveUser(user);

        if (matchmakingSearchRepository.existsByUser_IdAndStatus(
                userId,
                MatchmakingRequestStatus.SEARCHING
        )) {
            throw new ResourceConflictException("An active matchmaking search already exists.");
        }
        if (matchRepository.existsActiveMatchForUser(userId, ACTIVE_MATCH_STATUSES)) {
            throw new ResourceConflictException("The player already has a match in progress.");
        }

        // A search stores a stable, playable deck reference; invalid card definitions are rejected
        // before the request can be selected by the scheduler.
        Deck deck = findPlayableDeckForUser(userId, deckId);
        validateDeckCards(deckCardRepository.findAllByDeckIdWithCardDetails(deck.getId()));

        // Capture the current MMR once. Later rating changes must not reorder this queued search.
        PlayerRating playerRating = playerRatingRepository.findById(userId)
                .orElseGet(() -> playerRatingRepository.save(PlayerRating.builder()
                        .userId(userId)
                        .user(user)
                        .mmr(matchmakingProperties.getInitialMmr())
                        .build()));

        LocalDateTime now = LocalDateTime.now();
        MatchmakingRequest search = MatchmakingRequest.builder()
                .user(user)
                .deck(deck)
                .mmrAtEnqueue(playerRating.getMmr())
                .status(MatchmakingRequestStatus.SEARCHING)
                .expiresAt(now.plus(matchmakingProperties.getTimeout()))
                .build();

        // Flush the request so callers immediately receive its identifier and expiration deadline.
        MatchmakingRequest savedSearch = matchmakingSearchRepository.saveAndFlush(search);
        return toResponse(savedSearch);
    }

    /**
     * Returns the authenticated user's latest search that is queued or has just been matched.
     *
     * @param userId authenticated player identifier
     * @return the newest visible request
     */
    @Transactional(readOnly = true)
    public MatchmakingRequestResponse getCurrentSearch(UUID userId) {
        MatchmakingRequest search = matchmakingSearchRepository
                .findFirstByUser_IdAndStatusInOrderByCreatedAtDesc(userId, CURRENT_SEARCH_STATUSES)
                .orElseThrow(() -> new ResourceNotFoundException("Matchmaking request", "currentUser", userId));
        return toResponse(search);
    }

    /**
     * Returns a request after verifying that it belongs to the authenticated player.
     *
     * @param userId authenticated player identifier
     * @param requestId queue request identifier
     * @return request details
     */
    @Transactional(readOnly = true)
    public MatchmakingRequestResponse getSearch(UUID userId, Long requestId) {
        requirePositiveId(requestId, "request");
        MatchmakingRequest search = matchmakingSearchRepository.findById(requestId)
                .orElseThrow(() -> new ResourceNotFoundException("Matchmaking request", "id", requestId));
        ensureSearchOwnership(search, userId);
        return toResponse(search);
    }

    /**
     * Cancels a search that can still be selected from the queue.
     *
     * @param userId authenticated player identifier
     * @param requestId queue request identifier
     * @return the request after its status changes to CANCELLED
     */
    @Transactional
    public MatchmakingRequestResponse cancelSearch(UUID userId, Long requestId) {
        requirePositiveId(requestId, "request");
        MatchmakingRequest search = matchmakingSearchRepository.findByIdForUpdate(requestId)
                .orElseThrow(() -> new ResourceNotFoundException("Matchmaking request", "id", requestId));
        ensureSearchOwnership(search, userId);

        if (search.getStatus() == MatchmakingRequestStatus.MATCHED) {
            throw new ResourceConflictException("The search has already been matched to a match.");
        }
        if (search.getStatus() != MatchmakingRequestStatus.SEARCHING) {
            throw new ResourceConflictException("The search can no longer be canceled.");
        }

        search.setStatus(MatchmakingRequestStatus.CANCELLED);
        return toResponse(search);
    }

    /**
     * Returns a match exclusively to one of its two participants.
     *
     * @param userId authenticated participant identifier
     * @param matchId match identifier
     * @return match detail including deck names, replay, and unique card definitions
     */
    @Transactional(readOnly = true)
    public MatchResponse getMatch(UUID userId, Long matchId) {
        requirePositiveId(matchId, "match");
        Match match = matchRepository.findByIdWithDetails(matchId)
                .orElseThrow(() -> new ResourceNotFoundException("Match", "id", matchId));
        Challenge challenge = match.getChallenge();
        if (!challenge.getChallengerUser().getId().equals(userId)
                && !challenge.getChallengedUser().getId().equals(userId)) {
            throw new AccessDeniedException("You are not authorized to view this match.");
        }
        return toResponse(match);
    }

    /**
     * Returns the completed match history of the authenticated player, newest first.
     *
     * <p>The repository query already restricts rows to matches involving the requested user;
     * the deck name is resolved from that user's side of the challenge.</p>
     *
     * @param userId authenticated participant identifier
     * @return completed match summaries ordered from newest to oldest
     */
    @Transactional(readOnly = true)
    public List<MatchSummaryResponse> getCompletedMatches(UUID userId) {
        if (userId == null) {
            throw new IllegalArgumentException("An authenticated user is required.");
        }

        return matchRepository.findAllCompletedByParticipantId(userId, MatchStatus.COMPLETED)
                .stream()
                .sorted(Comparator.comparing(
                                Match::getEndedAt,
                                Comparator.nullsLast(Comparator.reverseOrder())
                        )
                        .thenComparing(
                                Match::getId,
                                Comparator.nullsLast(Comparator.reverseOrder())
                        ))
                .map(match -> toSummaryResponse(match, userId))
                .toList();
    }

    /**
     * Executes one short queue cycle. The PostgreSQL advisory lock prevents duplicate matches
     * even if multiple application instances are running.
     */
    @Transactional
    public void processQueue() {
        // Only one scheduler instance may inspect and mutate the queue during this transaction.
        if (!matchmakingSearchRepository.tryAcquireQueueLock()) {
            return;
        }

        LocalDateTime now = LocalDateTime.now();
        // Expiration is handled before selection so stale requests cannot become candidates.
        matchmakingSearchRepository.expireSearchingRequests(
                MatchmakingRequestStatus.SEARCHING,
                MatchmakingRequestStatus.EXPIRED,
                now
        );

        Optional<MatchmakingRequest> oldestSearch = matchmakingSearchRepository
                .findFirstByStatusAndExpiresAtAfterOrderByCreatedAtAscIdAsc(
                        MatchmakingRequestStatus.SEARCHING,
                        now
                );
        if (oldestSearch.isEmpty()) {
            return;
        }

        MatchmakingRequest firstSearch = oldestSearch.get();
        // Candidate ordering prefers the smallest MMR gap, then FIFO order, while compatibility
        // remains reciprocal: both players must currently accept the same difference.
        List<MatchmakingRequest> candidates = matchmakingSearchRepository
                .findAllByStatusAndExpiresAtAfterOrderByCreatedAtAscIdAsc(
                        MatchmakingRequestStatus.SEARCHING,
                        now
                )
                .stream()
                .filter(candidate -> !candidate.getId().equals(firstSearch.getId()))
                .filter(candidate -> !candidate.getUser().getId().equals(firstSearch.getUser().getId()))
                .filter(candidate -> matchmakingPolicy.areReciprocallyCompatible(firstSearch, candidate, now))
                .sorted(candidateOrdering(firstSearch))
                .toList();

        for (MatchmakingRequest candidate : candidates) {
            // The candidate list is only a snapshot. Lock and revalidate each row before pairing.
            MatchmakingRequest lockedCandidate = matchmakingSearchRepository
                    .findByIdForUpdate(candidate.getId())
                    .orElse(null);
            if (lockedCandidate == null
                    || lockedCandidate.getStatus() != MatchmakingRequestStatus.SEARCHING
                    || !lockedCandidate.getExpiresAt().isAfter(now)
                    || !matchmakingPolicy.areReciprocallyCompatible(firstSearch, lockedCandidate, now)) {
                continue;
            }

            if (tryCreateMatch(firstSearch, lockedCandidate, now)) {
                return;
            }
        }
    }

    private boolean tryCreateMatch(
            MatchmakingRequest firstSearch,
            MatchmakingRequest secondSearch,
            LocalDateTime now
    ) {
        // Revalidate both decks because a player may have edited or deleted a deck while waiting.
        Deck firstDeck = findPlayableDeckForMatch(firstSearch);
        if (firstDeck == null) {
            firstSearch.setStatus(MatchmakingRequestStatus.CANCELLED);
            return true;
        }

        Deck secondDeck = findPlayableDeckForMatch(secondSearch);
        if (secondDeck == null) {
            secondSearch.setStatus(MatchmakingRequestStatus.CANCELLED);
            return false;
        }

        List<DeckCard> firstDeckCards = deckCardRepository.findAllByDeckIdWithCardDetails(firstDeck.getId());
        if (!areDeckCardsValid(firstDeckCards)) {
            firstSearch.setStatus(MatchmakingRequestStatus.CANCELLED);
            return true;
        }
        List<DeckCard> secondDeckCards = deckCardRepository.findAllByDeckIdWithCardDetails(secondDeck.getId());
        if (!areDeckCardsValid(secondDeckCards)) {
            secondSearch.setStatus(MatchmakingRequestStatus.CANCELLED);
            return false;
        }

        // The active rules version is selected at pairing time and copied into the snapshot.
        GameRuleVersion rulesVersion = gameRuleVersionRepository.findFirstByActiveTrueOrderByIdDesc()
                .orElseThrow(() -> new IllegalStateException("No active game rules version exists."));

        // Automatic matchmaking creates an already-accepted challenge because both decks are known.
        Challenge challenge = challengeRepository.saveAndFlush(Challenge.builder()
                .challengerUser(firstSearch.getUser())
                .challengedUser(secondSearch.getUser())
                .challengerDeck(firstDeck)
                .challengedDeck(secondDeck)
                .rulesVersion(rulesVersion)
                .status(ChallengeStatus.ACCEPTED)
                .acceptedAt(now)
                .build());

        // Freeze all engine input before linking the queue requests to the match.
        challenge.initializeInputSnapshot(snapshotFactory.createSnapshot(
                challenge,
                firstDeckCards,
                secondDeckCards
        ));
        challengeRepository.saveAndFlush(challenge);

        Match match = matchRepository.saveAndFlush(Match.builder()
                .challenge(challenge)
                .status(MatchStatus.PENDING)
                .build());

        // Both searches point to the same match; the worker starts after commit below.
        firstSearch.setStatus(MatchmakingRequestStatus.MATCHED);
        firstSearch.setMatch(match);
        secondSearch.setStatus(MatchmakingRequestStatus.MATCHED);
        secondSearch.setMatch(match);
        executeAfterCommit(match.getId());
        return true;
    }

    /** Orders compatible candidates by MMR distance and then by queue age. */
    private Comparator<MatchmakingRequest> candidateOrdering(MatchmakingRequest firstSearch) {
        return Comparator.<MatchmakingRequest>comparingInt(
                        candidate -> mmrDifference(firstSearch, candidate)
                )
                .thenComparing(MatchmakingRequest::getCreatedAt)
                .thenComparing(MatchmakingRequest::getId);
    }

    /** Returns the absolute MMR distance used for deterministic candidate ordering. */
    private int mmrDifference(MatchmakingRequest firstSearch, MatchmakingRequest candidate) {
        return Math.abs(firstSearch.getMmrAtEnqueue() - candidate.getMmrAtEnqueue());
    }

    /** Validates ownership and READY state before locking a deck for queue entry. */
    private Deck findPlayableDeckForUser(UUID userId, Long deckId) {
        Deck existingDeck = deckRepository.findById(deckId)
                .orElseThrow(() -> new ResourceNotFoundException("Deck", "id", deckId));
        // Official starter templates are deliberately unowned; only a cloned personal starter
        // deck can enter matchmaking.
        if (existingDeck.getUser() == null || !existingDeck.getUser().getId().equals(userId)) {
            throw new AccessDeniedException("You are not authorized to use this deck.");
        }
        if (existingDeck.getDeletedAt() != null || existingDeck.getStatus() != DeckStatus.READY) {
            throw new ResourceConflictException("The selected deck is not valid for matchmaking.");
        }

        return deckRepository.findPlayableByIdAndUserIdForUpdate(deckId, userId, DeckStatus.READY)
                .orElseThrow(() -> new ResourceConflictException("The selected deck is not valid for matchmaking."));
    }

    /** Revalidates the deck captured by a queued request immediately before pairing. */
    private Deck findPlayableDeckForMatch(MatchmakingRequest search) {
        return deckRepository.findPlayableByIdAndUserIdForUpdate(
                        search.getDeck().getId(),
                        search.getUser().getId(),
                        DeckStatus.READY
                )
                .orElse(null);
    }

    /** Converts invalid card definitions into a conflict that prevents queue entry. */
    private void validateDeckCards(List<DeckCard> deckCards) {
        if (!areDeckCardsValid(deckCards)) {
            throw new ResourceConflictException("The selected deck is not valid for matchmaking.");
        }
    }

    /** Checks that every queued deck card is positive and references active catalog data. */
    private boolean areDeckCardsValid(List<DeckCard> deckCards) {
        return !deckCards.isEmpty() && deckCards.stream().allMatch(deckCard ->
                deckCard.getQuantity() > 0
                        && deckCard.getCard().isActive()
                        && deckCard.getCard().getFaction().isActive()
                        && deckCard.getCard().getSchool().isActive()
        );
    }

    /** Rejects deleted or disabled accounts from the queue. */
    private void ensureActiveUser(User user) {
        if (user.getAccountStatus() != AccountStatus.ACTIVE || user.getDeletedAt() != null) {
            throw new AccessDeniedException("This account cannot use matchmaking.");
        }
    }

    /** Validates identifiers before repository access. */
    private void requirePositiveId(Long id, String resource) {
        if (id == null || id <= 0) {
            throw new IllegalArgumentException("The " + resource + " identifier must be positive.");
        }
    }

    /** Prevents a player from reading or cancelling another player's queue request. */
    private void ensureSearchOwnership(MatchmakingRequest search, UUID userId) {
        if (!search.getUser().getId().equals(userId)) {
            throw new AccessDeniedException("You are not authorized to access this search.");
        }
    }

    /** Defers engine execution until the pairing transaction has committed successfully. */
    private void executeAfterCommit(Long matchId) {
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                matchExecutionService.executeAsync(matchId);
            }
        });
    }

    /** Maps the queue entity to the small polling response exposed by the controller. */
    private MatchmakingRequestResponse toResponse(MatchmakingRequest search) {
        return new MatchmakingRequestResponse(
                search.getId(),
                search.getDeck().getId(),
                search.getStatus(),
                search.getMatch() == null ? null : search.getMatch().getId(),
                search.getCreatedAt(),
                search.getExpiresAt()
        );
    }

    /** Maps a match and its eagerly loaded associations to the full detail response. */
    private MatchResponse toResponse(Match match) {
        MatchReplayAdapter.MatchReplayContent replayContent = matchReplayAdapter.prepare(
                match.getChallenge(), match.getReplay()
        );
        return new MatchResponse(
                match.getId(),
                match.getChallenge().getId(),
                match.getStatus(),
                match.getResult(),
                match.getWinnerUser() == null ? null : match.getWinnerUser().getId(),
                match.getPlayerOneFinalLife(),
                match.getPlayerTwoFinalLife(),
                match.getTotalRounds(),
                match.getEngineVersion(),
                match.getFailureReason(),
                replayContent.replay(),
                match.getStartedAt(),
                match.getEndedAt(),
                match.getCreatedAt(),
                match.getChallenge().getChallengerDeck() == null
                        ? null
                        : match.getChallenge().getChallengerDeck().getName(),
                match.getChallenge().getChallengedDeck() == null
                        ? null
                        : match.getChallenge().getChallengedDeck().getName(),
                replayContent.cardDefinitions()
        );
    }

    /** Builds a participant-relative history row and verifies ownership defensively. */
    private MatchSummaryResponse toSummaryResponse(Match match, UUID userId) {
        Challenge challenge = match.getChallenge();
        if (!challenge.getChallengerUser().getId().equals(userId)
                && !challenge.getChallengedUser().getId().equals(userId)) {
            throw new AccessDeniedException("You are not authorized to view this match.");
        }

        Deck playerDeck = challenge.getChallengerUser().getId().equals(userId)
                ? challenge.getChallengerDeck()
                : challenge.getChallengedDeck();

        if (playerDeck == null) {
            throw new IllegalStateException("A completed match must contain both player decks.");
        }

        return new MatchSummaryResponse(
                match.getId(),
                match.getEndedAt(),
                match.getResult(),
                outcomeFor(match, userId),
                playerDeck.getName()
        );
    }

    /** Converts the stored player-position result into the requesting player's outcome. */
    private MatchOutcome outcomeFor(Match match, UUID userId) {
        if (match.getResult() == MatchResult.DRAW) {
            return MatchOutcome.DRAW;
        }
        return match.getWinnerUser() != null && userId.equals(match.getWinnerUser().getId())
                ? MatchOutcome.WIN
                : MatchOutcome.LOSS;
    }
}
