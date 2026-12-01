package it.echoeswar.management.social.service;

import it.echoeswar.management.catalog.entity.Card;
import it.echoeswar.management.catalog.repository.CardRepository;
import it.echoeswar.management.collection.entity.UserCard;
import it.echoeswar.management.collection.entity.UserCardId;
import it.echoeswar.management.collection.repository.UserCardRepository;
import it.echoeswar.management.common.exception.ResourceConflictException;
import it.echoeswar.management.common.exception.ResourceNotFoundException;
import it.echoeswar.management.common.utils.BuildPageableResponse;
import it.echoeswar.management.deck.entity.DeckCard;
import it.echoeswar.management.deck.enumerated.DeckStatus;
import it.echoeswar.management.deck.enumerated.DeckType;
import it.echoeswar.management.deck.repository.DeckCardRepository;
import it.echoeswar.management.game.repository.MatchRepository;
import it.echoeswar.management.mission.service.MissionService;
import it.echoeswar.management.social.config.TradingProperties;
import it.echoeswar.management.social.entity.Friendship;
import it.echoeswar.management.social.entity.Trade;
import it.echoeswar.management.social.enumerated.FriendshipStatus;
import it.echoeswar.management.social.enumerated.TradeStatus;
import it.echoeswar.management.social.exception.ExpiredTradeProposalException;
import it.echoeswar.management.social.payload.request.CreateTradeRequest;
import it.echoeswar.management.social.payload.response.RequestedCardAvailabilityResponse;
import it.echoeswar.management.social.payload.response.TradeResponse;
import it.echoeswar.management.social.payload.response.TradingEligibilityResponse;
import it.echoeswar.management.social.repository.FriendshipRepository;
import it.echoeswar.management.social.repository.TradeRepository;
import it.echoeswar.management.user.entity.User;
import it.echoeswar.management.user.enumerated.AccountStatus;
import it.echoeswar.management.user.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Coordinates secure one-for-one trades between friends with an accepted friendship.
 *
 * <p>Within data-modifying flows, the lock order is deliberate: first the proposal, when present,
 * then users ordered by UUID, and finally collection rows. This lets concurrent requests acquire
 * resources in a consistent order and reduces the risk of deadlocks. Partial indexes and database
 * constraints remain the final safeguard.</p>
 */
@Service
public class TradeService {

    private static final List<DeckStatus> ACTIVE_DECK_STATUSES = List.of(
            DeckStatus.READY,
            DeckStatus.ARCHIVED
    );

    private final TradeRepository tradeRepository;
    private final FriendshipRepository friendshipRepository;
    private final UserRepository userRepository;
    private final CardRepository cardRepository;
    private final UserCardRepository userCardRepository;
    private final DeckCardRepository deckCardRepository;
    private final MatchRepository matchRepository;
    private final TradingProperties tradingProperties;
    private final Clock clock;
    private final MissionService missionService;

    @Autowired
    public TradeService(
            TradeRepository tradeRepository,
            FriendshipRepository friendshipRepository,
            UserRepository userRepository,
            CardRepository cardRepository,
            UserCardRepository userCardRepository,
            DeckCardRepository deckCardRepository,
            MatchRepository matchRepository,
            TradingProperties tradingProperties,
            Clock clock,
            MissionService missionService
    ) {
        this.tradeRepository = tradeRepository;
        this.friendshipRepository = friendshipRepository;
        this.userRepository = userRepository;
        this.cardRepository = cardRepository;
        this.userCardRepository = userCardRepository;
        this.deckCardRepository = deckCardRepository;
        this.matchRepository = matchRepository;
        this.tradingProperties = tradingProperties;
        this.clock = clock;
        this.missionService = missionService;
    }

    /** Backward-compatible constructor used by existing non-Spring callers. */
    public TradeService(
            TradeRepository tradeRepository,
            FriendshipRepository friendshipRepository,
            UserRepository userRepository,
            CardRepository cardRepository,
            UserCardRepository userCardRepository,
            DeckCardRepository deckCardRepository,
            MatchRepository matchRepository,
            TradingProperties tradingProperties,
            Clock clock
    ) {
        this(
                tradeRepository,
                friendshipRepository,
                userRepository,
                cardRepository,
                userCardRepository,
                deckCardRepository,
                matchRepository,
                tradingProperties,
                clock,
                null
        );
    }

    /**
     * Creates a pending proposal and reserves exactly one sender copy.
     */
    @Transactional
    public TradeResponse createProposal(UUID senderUserId, CreateTradeRequest request) {

        // The sender does not come from the HTTP body: it is the authenticated user passed by the controller.
        if (request.recipientId().equals(senderUserId))
            throw new IllegalArgumentException("You cannot trade cards with yourself.");

        // All transaction time calculations use the same injectable Clock.
        Instant now = clock.instant();
        // Locking users serializes simultaneous proposals and trades involving the same players.
        Map<UUID, User> lockedUsers = lockUsers(senderUserId, request.recipientId());
        User sender = lockedUsers.get(senderUserId);
        User recipient = lockedUsers.get(request.recipientId());
        ensureTradeAccountActive(sender);
        ensureTradeAccountActive(recipient);

        // An expired proposal is closed before this check so it does not occupy the outgoing slot.
        expirePendingTradesForSender(senderUserId, now);

        // The friendship and minimum requirements are verified for both participants.
        Friendship friendship = lockAcceptedFriendship(senderUserId, request.recipientId());
        ensureEligibleForTrade(sender, now);
        ensureEligibleForTrade(recipient, now);

        if (tradeRepository.existsBySenderUser_IdAndStatus(senderUserId, TradeStatus.PENDING)) {
            throw new ResourceConflictException("You already have an active outgoing trade proposal.");
        }

        // The trade is always one-for-one, and both cards must belong to the same tier/rarity.
        Card offeredCard = findCard(request.offeredCardId());
        Card requestedCard = findCard(request.requestedCardId());
        ensureSameRarity(offeredCard, requestedCard);

        // The owned quantities are locked here, making the availability check and reservation
        // a single atomic operation.
        Map<UserCardId, UserCard> lockedCards = lockCollectionCards(
                List.of(senderUserId, request.recipientId()),
                List.of(offeredCard.getId(), requestedCard.getId())
        );
        UserCard offeredCollectionCard = requireCollectionCard(
                lockedCards,
                senderUserId,
                offeredCard.getId(),
                "The offered card is not available in your collection."
        );
        UserCard requestedCollectionCard = requireCollectionCard(
                lockedCards,
                request.recipientId(),
                requestedCard.getId(),
                "The requested card is not available in the recipient's collection."
        );
        ensureAvailableCopy(offeredCollectionCard, "You do not have an available copy of the offered card.");
        ensureAvailableCopy(
                requestedCollectionCard,
                "The recipient does not have an available copy of the requested card."
        );

        // Only the offered card is reserved. The requested card remains available to the recipient
        // until the proposal is accepted.
        offeredCollectionCard.setReservedQuantity(offeredCollectionCard.getReservedQuantity() + 1);
        Trade trade = Trade.builder()
                .friendship(friendship)
                .senderUser(sender)
                .recipientUser(recipient)
                .offeredCard(offeredCard)
                .requestedCard(requestedCard)
                .status(TradeStatus.PENDING)
                .createdAt(now)
                .updatedAt(now)
                .expiresAt(now.plus(tradingProperties.getProposalExpiration()))
                .build();

        try {
            Trade savedTrade = tradeRepository.saveAndFlush(trade);
            return TradeResponse.from(savedTrade);
        } catch (DataIntegrityViolationException exception) {
            // The database partial index also protects against two requests created at the same instant.
            // An error unrelated to that index is propagated without obscuring its cause.
            if (isPendingOutgoingConstraintViolation(exception)) {
                throw new ResourceConflictException("You already have an active outgoing trade proposal.");
            }
            throw exception;
        }
    }

    /** Returns the requested proposal only to one of its two participants. */
    @Transactional
    public TradeResponse getTrade(UUID authenticatedUserId, Long tradeId) {
        requirePositiveTradeId(tradeId);
        Trade trade = tradeRepository.findByIdForUpdateWithDetails(tradeId)
                .orElseThrow(() -> new ResourceNotFoundException("Trade", "id", tradeId));
        ensureParticipant(trade, authenticatedUserId);
        // Reading may change state: if the deadline has passed, the reservation is released immediately.
        expireIfDue(trade, clock.instant());
        tradeRepository.flush();
        return TradeResponse.from(trade);
    }

    /** Returns a zero-based personal history page, optionally filtered by lifecycle state. */
    @Transactional
    public Map<String, Object> getTrades(
            UUID authenticatedUserId,
            TradeStatus status,
            int pageNumber,
            int pageSize
    ) {
        if (authenticatedUserId == null) {
            throw new IllegalArgumentException("An authenticated user is required.");
        }
        if (pageNumber < 0 || pageSize < 1) {
            throw new IllegalArgumentException("Page number must be non-negative and page size must be positive.");
        }

        // History also excludes proposals that are still PENDING but have already expired.
        expirePendingTrades(clock.instant());
        Pageable pageable = PageRequest.of(
                pageNumber,
                pageSize,
                Sort.by(Sort.Order.desc("createdAt"), Sort.Order.desc("id"))
        );
        Page<Trade> page = status == null
                ? tradeRepository.findAllBySenderUser_IdOrRecipientUser_Id(
                        authenticatedUserId,
                        authenticatedUserId,
                        pageable
                )
                : tradeRepository.findAllBySenderUser_IdOrRecipientUser_IdAndStatus(
                        authenticatedUserId,
                        authenticatedUserId,
                        status,
                        pageable
                );
        return BuildPageableResponse.buildPage(page.map(TradeResponse::from));
    }

    /** Returns currently pending proposals addressed to the authenticated user. */
    @Transactional
    public List<TradeResponse> getIncomingProposals(UUID authenticatedUserId) {
        if (authenticatedUserId == null) {
            throw new IllegalArgumentException("An authenticated user is required.");
        }
        expirePendingTrades(clock.instant());
        return tradeRepository.findAllByRecipientUser_IdAndStatusOrderByCreatedAtDesc(
                        authenticatedUserId,
                        TradeStatus.PENDING
                )
                .stream()
                .map(TradeResponse::from)
                .toList();
    }

    /** Returns currently pending proposals created by the authenticated user. */
    @Transactional
    public List<TradeResponse> getOutgoingProposals(UUID authenticatedUserId) {
        if (authenticatedUserId == null) {
            throw new IllegalArgumentException("An authenticated user is required.");
        }
        expirePendingTradesForSender(authenticatedUserId, clock.instant());
        return tradeRepository.findAllBySenderUser_IdAndStatusOrderByCreatedAtDesc(
                        authenticatedUserId,
                        TradeStatus.PENDING
                )
                .stream()
                .map(TradeResponse::from)
                .toList();
    }

    /** Explains the authenticated user's generic ability to create another proposal. */
    @Transactional
    public TradingEligibilityResponse getEligibility(UUID authenticatedUserId) {
        if (authenticatedUserId == null) {
            throw new IllegalArgumentException("An authenticated user is required.");
        }
        Instant now = clock.instant();
        User user = lockUsers(authenticatedUserId).get(authenticatedUserId);
        ensureTradeAccountActive(user);
        expirePendingTradesForSender(authenticatedUserId, now);

        // Eligibility is a snapshot of general requirements; it does not yet consider the recipient or cards.
        long completedValidMatches = matchRepository.countCompletedMatchesByParticipantId(authenticatedUserId);
        boolean tradingUnlocked = completedValidMatches >= tradingProperties.getRequiredValidMatches();
        Instant nextEligibleAt = nextEligibleAt(user);
        boolean cooldownActive = nextEligibleAt != null && now.isBefore(nextEligibleAt);
        boolean hasActiveOutgoingProposal = tradeRepository.existsBySenderUser_IdAndStatus(
                authenticatedUserId,
                TradeStatus.PENDING
        );
        return new TradingEligibilityResponse(
                tradingUnlocked,
                completedValidMatches,
                tradingProperties.getRequiredValidMatches(),
                cooldownActive,
                nextEligibleAt,
                hasActiveOutgoingProposal,
                tradingUnlocked && !cooldownActive && !hasActiveOutgoingProposal
        );
    }

    /**
     * Returns whether the designated recipient currently has an unreserved copy of the card
     * requested by a pending proposal. The availability is only a snapshot; acceptance validates
     * it again while performing the transfer.
     */
    @Transactional
    public RequestedCardAvailabilityResponse getRequestedCardAvailability(
            UUID authenticatedUserId,
            Long tradeId
    ) {
        requirePositiveTradeId(tradeId);
        Trade trade = tradeRepository.findByIdForUpdateWithDetails(tradeId)
                .orElseThrow(() -> new ResourceNotFoundException("Trade", "id", tradeId));
        ensureRecipient(trade, authenticatedUserId);

        if (expireIfDue(trade, clock.instant())) {
            tradeRepository.flush();
            return new RequestedCardAvailabilityResponse(false);
        }
        if (trade.getStatus() != TradeStatus.PENDING || trade.getRequestedCard() == null) {
            return new RequestedCardAvailabilityResponse(false);
        }

        boolean available = userCardRepository.findByUserIdAndCardIdForUpdate(
                        authenticatedUserId,
                        trade.getRequestedCard().getId()
                )
                .map(card -> card.getQuantity() - card.getReservedQuantity() > 0)
                .orElse(false);
        return new RequestedCardAvailabilityResponse(available);
    }

    /**
     * Atomically validates and completes a proposal as its designated recipient.
     */
    @Transactional(noRollbackFor = ExpiredTradeProposalException.class)
    public TradeResponse acceptProposal(UUID authenticatedUserId, Long tradeId) {
        requirePositiveTradeId(tradeId);
        Instant now = clock.instant();
        // The proposal lock prevents accept, reject, cancel, and expiry from completing it twice.
        Trade trade = tradeRepository.findByIdForUpdateWithDetails(tradeId)
                .orElseThrow(() -> new ResourceNotFoundException("Trade", "id", tradeId));
        ensureRecipient(trade, authenticatedUserId);
        if (expireIfDue(trade, now)) {
            // Flush before throwing: EXPIRED and the reservation release must remain persisted.
            tradeRepository.flush();
            throw new ExpiredTradeProposalException();
        }
        ensurePending(trade);

        // After locking the proposal, both users are locked to serialize cooldowns and transfers.
        UUID senderUserId = trade.getSenderUser().getId();
        UUID recipientUserId = trade.getRecipientUser().getId();
        Map<UUID, User> lockedUsers = lockUsers(senderUserId, recipientUserId);
        User sender = lockedUsers.get(senderUserId);
        User recipient = lockedUsers.get(recipientUserId);
        ensureTradeAccountActive(sender);
        ensureTradeAccountActive(recipient);

        // The friendship may have been removed after the proposal was created, so it must be revalidated.
        Friendship friendship = lockAcceptedFriendship(senderUserId, recipientUserId);
        if (!friendship.getId().equals(trade.getFriendship().getId())) {
            throw new ResourceConflictException("The trade is no longer authorized by the original friendship.");
        }
        ensureEligibleForTrade(sender, now);
        ensureEligibleForTrade(recipient, now);
        ensureSameRarity(trade.getOfferedCard(), trade.getRequestedCard());

        // Read the actual availability again: the recipient may have used their card in the meantime.
        Map<UserCardId, UserCard> lockedCards = lockCollectionCards(
                List.of(senderUserId, recipientUserId),
                List.of(trade.getOfferedCard().getId(), trade.getRequestedCard().getId())
        );
        UserCard senderOfferedCard = requireCollectionCard(
                lockedCards,
                senderUserId,
                trade.getOfferedCard().getId(),
                "The sender no longer owns the offered card."
        );
        UserCard recipientRequestedCard = requireCollectionCard(
                lockedCards,
                recipientUserId,
                trade.getRequestedCard().getId(),
                "The recipient no longer owns the requested card."
        );
        if (senderOfferedCard.getReservedQuantity() < 1 || senderOfferedCard.getQuantity() < 1) {
            throw new ResourceConflictException("The offered card is no longer correctly reserved.");
        }
        ensureAvailableCopy(
                recipientRequestedCard,
                "The recipient no longer has an available copy of the requested card."
        );

        // This method calculates the final state of every quantity before applying any changes.
        // If a check fails, @Transactional rolls back every partial transfer.
        transferCardsAndReconcileDecks(
                senderUserId,
                trade.getOfferedCard().getId(),
                recipientUserId,
                trade.getRequestedCard().getId(),
                lockedCards
        );

        // The cooldown starts only here, after both collections have been updated.
        trade.setStatus(TradeStatus.COMPLETED);
        trade.setCompletedAt(now);
        trade.setUpdatedAt(now);
        sender.setLastTradeCompletedAt(now);
        recipient.setLastTradeCompletedAt(now);
        if (missionService != null) {
            missionService.recordCompletedTrade(senderUserId, recipientUserId);
        }
        tradeRepository.flush();
        return TradeResponse.from(trade);
    }

    /** Rejects a non-expired pending proposal as its designated recipient. */
    @Transactional(noRollbackFor = ExpiredTradeProposalException.class)
    public TradeResponse rejectProposal(UUID authenticatedUserId, Long tradeId) {
        return closeProposal(authenticatedUserId, tradeId, TradeStatus.REJECTED);
    }

    /** Cancels a non-expired pending proposal as its sender. */
    @Transactional(noRollbackFor = ExpiredTradeProposalException.class)
    public TradeResponse cancelProposal(UUID authenticatedUserId, Long tradeId) {
        return closeProposal(authenticatedUserId, tradeId, TradeStatus.CANCELLED);
    }

    /**
     * Expires every pending proposal whose deadline has passed. It is idempotent because each
     * record is locked and transitioned only from PENDING.
     *
     * @return number of proposals transitioned during this invocation
     */
    @Transactional
    public int expirePendingTrades() {
        return expirePendingTrades(clock.instant());
    }

    private TradeResponse closeProposal(UUID authenticatedUserId, Long tradeId, TradeStatus terminalStatus) {
        requirePositiveTradeId(tradeId);
        Instant now = clock.instant();
        Trade trade = tradeRepository.findByIdForUpdateWithDetails(tradeId)
                .orElseThrow(() -> new ResourceNotFoundException("Trade", "id", tradeId));

        // REJECTED is an action by the recipient; CANCELLED is an action by the sender.
        if (terminalStatus == TradeStatus.REJECTED) {
            ensureRecipient(trade, authenticatedUserId);
        } else {
            ensureSender(trade, authenticatedUserId);
        }
        if (expireIfDue(trade, now)) {
            tradeRepository.flush();
            throw new ExpiredTradeProposalException();
        }
        ensurePending(trade);
        // Rejection and cancellation do not transfer cards; they only release the sender's copy.
        releaseReservation(trade);
        trade.setStatus(terminalStatus);
        trade.setUpdatedAt(now);
        tradeRepository.flush();
        return TradeResponse.from(trade);
    }

    private int expirePendingTrades(Instant now) {
        // The repository returns and locks only PENDING proposals that are already past their expiry.
        List<Trade> expiredTrades = tradeRepository.findAllByStatusAndExpiresAtLessThanEqualForUpdate(
                TradeStatus.PENDING,
                now
        );
        int expiredCount = 0;
        for (Trade trade : expiredTrades) {
            if (expireIfDue(trade, now)) {
                expiredCount++;
            }
        }
        if (expiredCount > 0) {
            tradeRepository.flush();
        }
        return expiredCount;
    }

    private void expirePendingTradesForSender(UUID senderUserId, Instant now) {
        List<Trade> expiredTrades = tradeRepository
                .findAllBySenderUser_IdAndStatusAndExpiresAtLessThanEqualForUpdate(
                        senderUserId,
                        TradeStatus.PENDING,
                        now
                );
        boolean changed = false;
        for (Trade trade : expiredTrades) {
            changed |= expireIfDue(trade, now);
        }
        if (changed) {
            tradeRepository.flush();
        }
    }

    /** Returns true only when this call actually transitions a due pending proposal. */
    private boolean expireIfDue(Trade trade, Instant now) {
        // Equality with the expiry time means the proposal has already expired, which is why this uses isAfter.
        if (trade.getStatus() != TradeStatus.PENDING || trade.getExpiresAt().isAfter(now)) {
            return false;
        }
        releaseReservation(trade);
        trade.setStatus(TradeStatus.EXPIRED);
        trade.setUpdatedAt(now);
        return true;
    }

    private void releaseReservation(Trade trade) {
        // The collection row is also locked during release so the counter cannot fall below zero.
        UserCard offeredCollectionCard = userCardRepository.findByUserIdAndCardIdForUpdate(
                        trade.getSenderUser().getId(),
                        trade.getOfferedCard().getId()
                )
                .orElseThrow(() -> new IllegalStateException(
                        "A pending trade is missing its reserved offered-card collection row."
                ));
        if (offeredCollectionCard.getReservedQuantity() < 1) {
            throw new IllegalStateException("A pending trade has no reservation to release.");
        }
        offeredCollectionCard.setReservedQuantity(offeredCollectionCard.getReservedQuantity() - 1);
    }

    /**
     * Calculates final quantities before mutating any row, reconciles decks against those final
     * quantities, then applies all collection changes in one transaction.
     */
    private void transferCardsAndReconcileDecks(
            UUID senderUserId,
            long offeredCardId,
            UUID recipientUserId,
            long requestedCardId,
            Map<UserCardId, UserCard> lockedCards
    ) {
        // Each delta represents a net change in quantity and reserved quantity for a user-card pair.
        // Using a map also correctly handles the edge case where both cards are the same.
        Map<UserCardId, CollectionChange> changes = new LinkedHashMap<>();
        addChange(changes, senderUserId, offeredCardId, -1, -1);
        addChange(changes, recipientUserId, requestedCardId, -1, 0);
        addChange(changes, senderUserId, requestedCardId, 1, 0);
        addChange(changes, recipientUserId, offeredCardId, 1, 0);

        // Calculate everything in memory first so no inconsistent intermediate state is ever persisted.
        Map<UserCardId, FinalCollectionState> finalStates = new HashMap<>();
        List<UserCard> rowsToDelete = new ArrayList<>();
        List<CollectionChangeForNewRow> rowsToCreate = new ArrayList<>();
        for (Map.Entry<UserCardId, CollectionChange> entry : changes.entrySet()) {
            UserCardId key = entry.getKey();
            CollectionChange change = entry.getValue();
            UserCard existing = lockedCards.get(key);
            if (existing == null) {
                if (change.quantityDelta() <= 0 || change.reservedQuantityDelta() != 0) {
                    throw new ResourceConflictException("A required card is no longer available for this trade.");
                }
                finalStates.put(key, new FinalCollectionState(change.quantityDelta(), 0));
                rowsToCreate.add(new CollectionChangeForNewRow(key, change.quantityDelta()));
                continue;
            }

            int finalQuantity = existing.getQuantity() + change.quantityDelta();
            int finalReservedQuantity = existing.getReservedQuantity() + change.reservedQuantityDelta();
            if (finalQuantity < 0 || finalReservedQuantity < 0 || finalReservedQuantity > finalQuantity) {
                throw new ResourceConflictException("The card quantities no longer permit this trade.");
            }
            finalStates.put(key, new FinalCollectionState(finalQuantity, finalReservedQuantity));
            if (finalQuantity == 0) {
                if (finalReservedQuantity != 0) {
                    throw new IllegalStateException("A zero-quantity collection row cannot retain a reservation.");
                }
                rowsToDelete.add(existing);
            } else {
                existing.setQuantity(finalQuantity);
                existing.setReservedQuantity(finalReservedQuantity);
            }
        }

        // Decks share collection copies in the existing model. If the new availability is insufficient,
        // excess copies are removed from the affected decks.
        reconcileActiveDeckCards(
                senderUserId,
                offeredCardId,
                availableAfter(finalStates, senderUserId, offeredCardId)
        );
        reconcileActiveDeckCards(
                recipientUserId,
                requestedCardId,
                availableAfter(finalStates, recipientUserId, requestedCardId)
        );

        // A quantity of zero is not allowed by the schema: the row is deleted, while a newly
        // received card creates or increments the row through an atomic UPSERT.
        if (!rowsToDelete.isEmpty()) {
            userCardRepository.deleteAll(rowsToDelete);
        }
        for (CollectionChangeForNewRow newRow : rowsToCreate) {
            userCardRepository.incrementQuantity(
                    newRow.key().getUserId(),
                    newRow.key().getCardId(),
                    newRow.quantity()
            );
        }
    }

    private void reconcileActiveDeckCards(UUID userId, long cardId, int availableQuantity) {
        // Locking custom deck_cards rows prevents a deck update from reinserting copies while the
        // trade reduces them. STARTER rows are intentionally excluded because they are not backed
        // by UserCard quantities and must remain immutable.
        List<DeckCard> affectedDeckCards = deckCardRepository.findActiveByUserIdAndCardIdAndDeckTypeForUpdate(
                userId,
                cardId,
                ACTIVE_DECK_STATUSES,
                DeckType.CUSTOM
        );
        if (affectedDeckCards.isEmpty()) {
            return;
        }

        List<DeckCard> entriesToRemove = new ArrayList<>();
        for (DeckCard deckCard : affectedDeckCards) {
            if (deckCard.getQuantity() <= availableQuantity) {
                continue;
            }
            // Removing copies makes the deck incomplete, so archive it to prevent its use in matchmaking.
            // The user can return it to READY by updating it with a valid composition.
            if (deckCard.getDeck().getStatus() == DeckStatus.READY) {
                deckCard.getDeck().setStatus(DeckStatus.ARCHIVED);
            }
            if (availableQuantity == 0) {
                entriesToRemove.add(deckCard);
            } else {
                deckCard.setQuantity(availableQuantity);
            }
        }
        if (!entriesToRemove.isEmpty()) {
            deckCardRepository.deleteAll(entriesToRemove);
        }
    }

    private int availableAfter(
            Map<UserCardId, FinalCollectionState> finalStates,
            UUID userId,
            long cardId
    ) {
        FinalCollectionState state = finalStates.get(new UserCardId(userId, cardId));
        if (state == null) {
            throw new IllegalStateException("The final collection state is missing a transferred card.");
        }
        return state.quantity() - state.reservedQuantity();
    }

    private void addChange(
            Map<UserCardId, CollectionChange> changes,
            UUID userId,
            long cardId,
            int quantityDelta,
            int reservedQuantityDelta
    ) {
        UserCardId key = new UserCardId(userId, cardId);
        changes.merge(
                key,
                new CollectionChange(quantityDelta, reservedQuantityDelta),
                (left, right) -> new CollectionChange(
                        left.quantityDelta() + right.quantityDelta(),
                        left.reservedQuantityDelta() + right.reservedQuantityDelta()
                )
        );
    }

    private Map<UserCardId, UserCard> lockCollectionCards(
            Collection<UUID> userIds,
            Collection<Long> cardIds
    ) {
        // Sorting users and cards stabilizes the order in which concurrent transactions acquire locks.
        Map<UserCardId, UserCard> result = new HashMap<>();
        for (UserCard userCard : userCardRepository.findAllByUserIdInAndCardIdInForUpdate(
                userIds.stream().distinct().sorted(Comparator.comparing(UUID::toString)).toList(),
                cardIds.stream().distinct().sorted().toList()
        )) {
            result.put(userCard.getId(), userCard);
        }
        return result;
    }

    private UserCard requireCollectionCard(
            Map<UserCardId, UserCard> cards,
            UUID userId,
            long cardId,
            String unavailableMessage
    ) {
        UserCard card = cards.get(new UserCardId(userId, cardId));
        if (card == null) {
            throw new ResourceConflictException(unavailableMessage);
        }
        return card;
    }

    private void ensureAvailableCopy(UserCard collectionCard, String unavailableMessage) {
        if (collectionCard.getQuantity() - collectionCard.getReservedQuantity() < 1) {
            throw new ResourceConflictException(unavailableMessage);
        }
    }

    private Map<UUID, User> lockUsers(UUID... userIds) {
        // UUID.compareTo uses signed longs; the textual representation is also used for canonical friendship
        // ordering and keeps lock ordering consistent throughout the application.
        List<UUID> orderedUserIds = List.of(userIds).stream()
                .distinct()
                .sorted(Comparator.comparing(UUID::toString))
                .toList();
        Map<UUID, User> users = new LinkedHashMap<>();
        for (UUID userId : orderedUserIds) {
            User user = userRepository.findByIdForUpdate(userId)
                    .orElseThrow(() -> new ResourceNotFoundException("User", "id", userId));
            users.put(userId, user);
        }
        return users;
    }

    private Friendship lockAcceptedFriendship(UUID firstParticipantId, UUID secondParticipantId) {
        // Friendships are stored as canonical pairs (user_a_id < user_b_id), so the order must be reconstructed.
        UUID canonicalFirstUserId = firstParticipantId.toString().compareTo(secondParticipantId.toString()) < 0
                ? firstParticipantId
                : secondParticipantId;
        UUID canonicalSecondUserId = canonicalFirstUserId.equals(firstParticipantId)
                ? secondParticipantId
                : firstParticipantId;
        return friendshipRepository.findByFirstUserIdAndSecondUserIdAndStatusForUpdate(
                        canonicalFirstUserId,
                        canonicalSecondUserId,
                        FriendshipStatus.ACCEPTED
                )
                .orElseThrow(() -> new ResourceConflictException(
                        "Trading is allowed only between users with an accepted friendship."
                ));
    }

    private Card findCard(Long cardId) {
        if (cardId == null || cardId <= 0) {
            throw new IllegalArgumentException("Card identifiers must be positive.");
        }
        return cardRepository.findById(cardId)
                .orElseThrow(() -> new ResourceNotFoundException("Card", "id", cardId));
    }

    private void ensureSameRarity(Card offeredCard, Card requestedCard) {
        if (offeredCard.getTier().getCode() != requestedCard.getTier().getCode()) {
            throw new ResourceConflictException("The offered and requested cards must have the same rarity.");
        }
    }

    private void ensureEligibleForTrade(User user, Instant now) {
        // The current model considers a match valid when its status is COMPLETED.
        long completedMatches = matchRepository.countCompletedMatchesByParticipantId(user.getId());
        if (completedMatches < tradingProperties.getRequiredValidMatches()) {
            throw new ResourceConflictException(
                    "User " + user.getId() + " has not completed enough valid matches to trade."
            );
        }
        // At the exact 48-hour boundary, now.isBefore(...) is false and the player may trade again.
        Instant nextEligibleAt = nextEligibleAt(user);
        if (nextEligibleAt != null && now.isBefore(nextEligibleAt)) {
            throw new ResourceConflictException("This user is still in the trade cooldown period.");
        }
    }

    private Instant nextEligibleAt(User user) {
        return user.getLastTradeCompletedAt() == null
                ? null
                : user.getLastTradeCompletedAt().plus(tradingProperties.getCooldown());
    }

    private void ensureTradeAccountActive(User user) {
        if (user.getAccountStatus() != AccountStatus.ACTIVE || user.getDeletedAt() != null) {
            throw new ResourceConflictException("Only active users may participate in trades.");
        }
    }

    private void ensurePending(Trade trade) {
        if (trade.getStatus() != TradeStatus.PENDING) {
            throw new ResourceConflictException("The trade proposal is no longer pending.");
        }
    }

    private void ensureParticipant(Trade trade, UUID userId) {
        if (!trade.getSenderUser().getId().equals(userId)
                && !trade.getRecipientUser().getId().equals(userId)) {
            throw new AccessDeniedException("You are not authorized to access this trade proposal.");
        }
    }

    private void ensureRecipient(Trade trade, UUID userId) {
        if (!trade.getRecipientUser().getId().equals(userId)) {
            throw new AccessDeniedException("Only the designated recipient can perform this action.");
        }
    }

    private void ensureSender(Trade trade, UUID userId) {
        if (!trade.getSenderUser().getId().equals(userId)) {
            throw new AccessDeniedException("Only the sender can cancel this trade proposal.");
        }
    }

    private void requirePositiveTradeId(Long tradeId) {
        if (tradeId == null || tradeId <= 0) {
            throw new IllegalArgumentException("The trade identifier must be positive.");
        }
    }

    private boolean isPendingOutgoingConstraintViolation(DataIntegrityViolationException exception) {
        Throwable current = exception;
        while (current != null) {
            if (current instanceof ConstraintViolationException constraintViolationException
                    && "ux_trades_pending_proposer".equals(constraintViolationException.getConstraintName())) {
                return true;
            }
            String message = current.getMessage();
            if (message != null && message.contains("ux_trades_pending_proposer")) {
                return true;
            }
            current = current.getCause();
        }
        return false;
    }

    private record CollectionChange(int quantityDelta, int reservedQuantityDelta) {
    }

    private record FinalCollectionState(int quantity, int reservedQuantity) {
    }

    private record CollectionChangeForNewRow(UserCardId key, int quantity) {
    }
}
