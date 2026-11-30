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
import it.echoeswar.management.game.enumerated.MatchStatus;
import it.echoeswar.management.game.matchmaking.ProgressiveMatchmakingPolicy;
import it.echoeswar.management.game.payload.response.MatchResponse;
import it.echoeswar.management.game.payload.response.MatchmakingRequestResponse;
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

    /**
     * Adds a player to the queue with their rating captured at the time of entry.
     */
    @Transactional
    public MatchmakingRequestResponse createSearch(UUID userId, Long deckId) {
        if (userId == null || deckId == null || deckId <= 0) {
            throw new IllegalArgumentException("User and deck are required.");
        }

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

        Deck deck = findPlayableDeckForUser(userId, deckId);
        validateDeckCards(deckCardRepository.findAllByDeckIdWithCardDetails(deck.getId()));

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

        MatchmakingRequest savedSearch = matchmakingSearchRepository.saveAndFlush(search);
        return toResponse(savedSearch);
    }

    /**
     * Returns the authenticated user's latest search that is queued or has just been matched.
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
     * Executes one short queue cycle. The PostgreSQL advisory lock prevents duplicate matches
     * even if multiple application instances are running.
     */
    @Transactional
    public void processQueue() {
        if (!matchmakingSearchRepository.tryAcquireQueueLock()) {
            return;
        }

        LocalDateTime now = LocalDateTime.now();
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

        GameRuleVersion rulesVersion = gameRuleVersionRepository.findFirstByActiveTrueOrderByIdDesc()
                .orElseThrow(() -> new IllegalStateException("No active game rules version exists."));

        Challenge challenge = challengeRepository.saveAndFlush(Challenge.builder()
                .challengerUser(firstSearch.getUser())
                .challengedUser(secondSearch.getUser())
                .challengerDeck(firstDeck)
                .challengedDeck(secondDeck)
                .rulesVersion(rulesVersion)
                .status(ChallengeStatus.ACCEPTED)
                .acceptedAt(now)
                .build());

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

        firstSearch.setStatus(MatchmakingRequestStatus.MATCHED);
        firstSearch.setMatch(match);
        secondSearch.setStatus(MatchmakingRequestStatus.MATCHED);
        secondSearch.setMatch(match);
        executeAfterCommit(match.getId());
        return true;
    }

    private Comparator<MatchmakingRequest> candidateOrdering(MatchmakingRequest firstSearch) {
        return Comparator.<MatchmakingRequest>comparingInt(
                        candidate -> mmrDifference(firstSearch, candidate)
                )
                .thenComparing(MatchmakingRequest::getCreatedAt)
                .thenComparing(MatchmakingRequest::getId);
    }

    private int mmrDifference(MatchmakingRequest firstSearch, MatchmakingRequest candidate) {
        return Math.abs(firstSearch.getMmrAtEnqueue() - candidate.getMmrAtEnqueue());
    }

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

    private Deck findPlayableDeckForMatch(MatchmakingRequest search) {
        return deckRepository.findPlayableByIdAndUserIdForUpdate(
                        search.getDeck().getId(),
                        search.getUser().getId(),
                        DeckStatus.READY
                )
                .orElse(null);
    }

    private void validateDeckCards(List<DeckCard> deckCards) {
        if (!areDeckCardsValid(deckCards)) {
            throw new ResourceConflictException("The selected deck is not valid for matchmaking.");
        }
    }

    private boolean areDeckCardsValid(List<DeckCard> deckCards) {
        return !deckCards.isEmpty() && deckCards.stream().allMatch(deckCard ->
                deckCard.getQuantity() > 0
                        && deckCard.getCard().isActive()
                        && deckCard.getCard().getFaction().isActive()
                        && deckCard.getCard().getSchool().isActive()
        );
    }

    private void ensureActiveUser(User user) {
        if (user.getAccountStatus() != AccountStatus.ACTIVE || user.getDeletedAt() != null) {
            throw new AccessDeniedException("This account cannot use matchmaking.");
        }
    }

    private void requirePositiveId(Long id, String resource) {
        if (id == null || id <= 0) {
            throw new IllegalArgumentException("The " + resource + " identifier must be positive.");
        }
    }

    private void ensureSearchOwnership(MatchmakingRequest search, UUID userId) {
        if (!search.getUser().getId().equals(userId)) {
            throw new AccessDeniedException("You are not authorized to access this search.");
        }
    }

    private void executeAfterCommit(Long matchId) {
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                matchExecutionService.executeAsync(matchId);
            }
        });
    }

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

    private MatchResponse toResponse(Match match) {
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
                match.getReplay(),
                match.getStartedAt(),
                match.getEndedAt(),
                match.getCreatedAt()
        );
    }
}
