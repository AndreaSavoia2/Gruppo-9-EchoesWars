package it.echoeswar.management.social.service;

import it.echoeswar.management.catalog.entity.Card;
import it.echoeswar.management.catalog.entity.Tier;
import it.echoeswar.management.catalog.enumerated.TierCode;
import it.echoeswar.management.catalog.repository.CardRepository;
import it.echoeswar.management.collection.entity.UserCard;
import it.echoeswar.management.collection.entity.UserCardId;
import it.echoeswar.management.collection.repository.UserCardRepository;
import it.echoeswar.management.common.exception.ResourceConflictException;
import it.echoeswar.management.deck.entity.Deck;
import it.echoeswar.management.deck.entity.DeckCard;
import it.echoeswar.management.deck.enumerated.DeckStatus;
import it.echoeswar.management.deck.enumerated.DeckType;
import it.echoeswar.management.deck.repository.DeckCardRepository;
import it.echoeswar.management.game.repository.MatchRepository;
import it.echoeswar.management.social.config.TradingProperties;
import it.echoeswar.management.social.entity.Friendship;
import it.echoeswar.management.social.entity.Trade;
import it.echoeswar.management.social.enumerated.FriendshipStatus;
import it.echoeswar.management.social.enumerated.TradeStatus;
import it.echoeswar.management.social.payload.request.CreateTradeRequest;
import it.echoeswar.management.social.payload.response.RequestedCardAvailabilityResponse;
import it.echoeswar.management.social.payload.response.TradeResponse;
import it.echoeswar.management.social.payload.response.TradingEligibilityResponse;
import it.echoeswar.management.social.repository.FriendshipRepository;
import it.echoeswar.management.social.repository.TradeRepository;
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
import org.springframework.security.access.AccessDeniedException;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.lenient;

/**
 * Focused unit tests for the business boundaries of the transactional trading service.
 *
 * <p>Repository locking, constraints, and rollback behavior are provided by PostgreSQL and are
 * covered by the production migration; these tests verify that the service reaches those guarded
 * operations with the correct state changes.</p>
 */
@ExtendWith(MockitoExtension.class)
class TradeServiceTest {

    private static final UUID SENDER_ID = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private static final UUID RECIPIENT_ID = UUID.fromString("00000000-0000-0000-0000-000000000002");
    private static final UUID THIRD_USER_ID = UUID.fromString("00000000-0000-0000-0000-000000000003");
    private static final long OFFERED_CARD_ID = 10L;
    private static final long REQUESTED_CARD_ID = 20L;
    private static final long TRADE_ID = 88L;
    private static final Instant NOW = Instant.parse("2026-11-26T10:00:00Z");

    @Mock
    private TradeRepository tradeRepository;
    @Mock
    private FriendshipRepository friendshipRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private CardRepository cardRepository;
    @Mock
    private UserCardRepository userCardRepository;
    @Mock
    private DeckCardRepository deckCardRepository;
    @Mock
    private MatchRepository matchRepository;
    @Captor
    private ArgumentCaptor<Trade> tradeCaptor;

    private TradeService tradeService;
    private TradingProperties properties;
    private User sender;
    private User recipient;
    private Card offeredCard;
    private Card requestedCard;
    private Friendship friendship;

    @BeforeEach
    void setUp() {
        properties = new TradingProperties();
        properties.setRequiredValidMatches(10);
        properties.setCooldown(Duration.ofHours(48));
        properties.setProposalExpiration(Duration.ofHours(24));

        tradeService = new TradeService(
                tradeRepository,
                friendshipRepository,
                userRepository,
                cardRepository,
                userCardRepository,
                deckCardRepository,
                matchRepository,
                properties,
                Clock.fixed(NOW, ZoneOffset.UTC)
        );
        sender = user(SENDER_ID, "sender");
        recipient = user(RECIPIENT_ID, "recipient");
        offeredCard = card(OFFERED_CARD_ID, TierCode.RARE);
        requestedCard = card(REQUESTED_CARD_ID, TierCode.RARE);
        friendship = Friendship.builder()
                .id(5L)
                .firstUser(sender)
                .secondUser(recipient)
                .requestedByUser(sender)
                .status(FriendshipStatus.ACCEPTED)
                .build();
    }

    @Test
    void createProposalReservesOfferedCopyAndSetsExactExpiry() {
        arrangeCreateHappyPath();
        UserCard offered = userCard(sender, offeredCard, 2, 0);
        UserCard requested = userCard(recipient, requestedCard, 3, 0);
        when(userCardRepository.findAllByUserIdInAndCardIdInForUpdate(anyCollection(), anyCollection()))
                .thenReturn(List.of(offered, requested));
        when(tradeRepository.saveAndFlush(any(Trade.class))).thenAnswer(invocation -> {
            Trade saved = invocation.getArgument(0);
            saved.setId(TRADE_ID);
            return saved;
        });

        TradeResponse response = tradeService.createProposal(
                SENDER_ID,
                new CreateTradeRequest(RECIPIENT_ID, OFFERED_CARD_ID, REQUESTED_CARD_ID)
        );

        assertEquals(1, offered.getReservedQuantity());
        assertEquals(TradeStatus.PENDING, response.status());
        assertEquals(NOW, response.createdAt());
        assertEquals(NOW.plus(Duration.ofHours(24)), response.expiresAt());
        verify(tradeRepository).saveAndFlush(tradeCaptor.capture());
        assertEquals(friendship, tradeCaptor.getValue().getFriendship());
        assertEquals(sender, tradeCaptor.getValue().getSenderUser());
        assertEquals(recipient, tradeCaptor.getValue().getRecipientUser());
    }

    @Test
    void createProposalRejectsSelfTradeBeforeTouchingPersistence() {
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> tradeService.createProposal(
                        SENDER_ID,
                        new CreateTradeRequest(SENDER_ID, OFFERED_CARD_ID, REQUESTED_CARD_ID)
                )
        );

        assertTrue(exception.getMessage().contains("yourself"));
        verify(userRepository, never()).findByIdForUpdate(any());
    }

    @Test
    void createProposalRejectsUsersWhoAreNotAcceptedFriends() {
        arrangeLockedUsers();
        when(tradeRepository.findAllBySenderUser_IdAndStatusAndExpiresAtLessThanEqualForUpdate(
                eq(SENDER_ID), eq(TradeStatus.PENDING), eq(NOW)
        )).thenReturn(List.of());
        when(friendshipRepository.findByFirstUserIdAndSecondUserIdAndStatusForUpdate(
                any(), any(), eq(FriendshipStatus.ACCEPTED)
        )).thenReturn(Optional.empty());

        assertThrows(
                ResourceConflictException.class,
                () -> tradeService.createProposal(
                        SENDER_ID,
                        new CreateTradeRequest(RECIPIENT_ID, OFFERED_CARD_ID, REQUESTED_CARD_ID)
                )
        );
        verify(cardRepository, never()).findById(anyLong());
    }

    @Test
    void createProposalRejectsInsufficientCompletedMatches() {
        arrangeLockedUsers();
        when(tradeRepository.findAllBySenderUser_IdAndStatusAndExpiresAtLessThanEqualForUpdate(
                eq(SENDER_ID), eq(TradeStatus.PENDING), eq(NOW)
        )).thenReturn(List.of());
        arrangeAcceptedFriendship();
        when(matchRepository.countCompletedMatchesByParticipantId(any())).thenReturn(9L);

        assertThrows(
                ResourceConflictException.class,
                () -> tradeService.createProposal(
                        SENDER_ID,
                        new CreateTradeRequest(RECIPIENT_ID, OFFERED_CARD_ID, REQUESTED_CARD_ID)
                )
        );
        verify(cardRepository, never()).findById(anyLong());
    }

    @Test
    void createProposalRejectsDifferentRarities() {
        arrangeCreateHappyPath();
        Card legendaryRequested = card(REQUESTED_CARD_ID, TierCode.LEGENDARY);
        when(cardRepository.findById(OFFERED_CARD_ID)).thenReturn(Optional.of(offeredCard));
        when(cardRepository.findById(REQUESTED_CARD_ID)).thenReturn(Optional.of(legendaryRequested));

        assertThrows(
                ResourceConflictException.class,
                () -> tradeService.createProposal(
                        SENDER_ID,
                        new CreateTradeRequest(RECIPIENT_ID, OFFERED_CARD_ID, REQUESTED_CARD_ID)
                )
        );
        verify(userCardRepository, never()).findAllByUserIdInAndCardIdInForUpdate(anyCollection(), anyCollection());
    }

    @Test
    void createProposalRejectsAnAlreadyReservedOfferedCard() {
        arrangeCreateHappyPath();
        UserCard unavailableOffered = userCard(sender, offeredCard, 1, 1);
        UserCard requested = userCard(recipient, requestedCard, 1, 0);
        when(userCardRepository.findAllByUserIdInAndCardIdInForUpdate(anyCollection(), anyCollection()))
                .thenReturn(List.of(unavailableOffered, requested));

        assertThrows(
                ResourceConflictException.class,
                () -> tradeService.createProposal(
                        SENDER_ID,
                        new CreateTradeRequest(RECIPIENT_ID, OFFERED_CARD_ID, REQUESTED_CARD_ID)
                )
        );
        assertEquals(1, unavailableOffered.getReservedQuantity());
        verify(tradeRepository, never()).saveAndFlush(any());
    }

    @Test
    void createProposalRejectsACardThatExistsOnlyInAStarterDeck() {
        arrangeCreateHappyPath();
        // Starter cards intentionally have no UserCard row. Keeping only the requested card in
        // the locked collection simulates an offered catalog card that exists in the starter deck
        // but was never granted to the player's tradable collection.
        UserCard requested = userCard(recipient, requestedCard, 1, 0);
        when(userCardRepository.findAllByUserIdInAndCardIdInForUpdate(anyCollection(), anyCollection()))
                .thenReturn(List.of(requested));

        assertThrows(
                ResourceConflictException.class,
                () -> tradeService.createProposal(
                        SENDER_ID,
                        new CreateTradeRequest(RECIPIENT_ID, OFFERED_CARD_ID, REQUESTED_CARD_ID)
                )
        );

        verify(tradeRepository, never()).saveAndFlush(any());
    }

    @Test
    void createProposalRejectsAnotherActiveOutgoingProposal() {
        arrangeLockedUsers();
        when(tradeRepository.findAllBySenderUser_IdAndStatusAndExpiresAtLessThanEqualForUpdate(
                eq(SENDER_ID), eq(TradeStatus.PENDING), eq(NOW)
        )).thenReturn(List.of());
        arrangeAcceptedFriendship();
        arrangeEligibleParticipants();
        when(tradeRepository.existsBySenderUser_IdAndStatus(SENDER_ID, TradeStatus.PENDING)).thenReturn(true);

        assertThrows(
                ResourceConflictException.class,
                () -> tradeService.createProposal(
                        SENDER_ID,
                        new CreateTradeRequest(RECIPIENT_ID, OFFERED_CARD_ID, REQUESTED_CARD_ID)
                )
        );
        verify(cardRepository, never()).findById(anyLong());
    }

    @Test
    void acceptProposalTransfersBothCardsReleasesReservationAndStartsCooldownForBothUsers() {
        Trade trade = pendingTrade(NOW.plus(Duration.ofHours(1)));
        UserCard senderOffered = userCard(sender, offeredCard, 2, 1);
        UserCard senderRequested = userCard(sender, requestedCard, 2, 0);
        UserCard recipientOffered = userCard(recipient, offeredCard, 1, 0);
        UserCard recipientRequested = userCard(recipient, requestedCard, 2, 0);
        arrangeAcceptance(trade, List.of(senderOffered, senderRequested, recipientOffered, recipientRequested));

        TradeResponse result = tradeService.acceptProposal(RECIPIENT_ID, TRADE_ID);

        assertEquals(TradeStatus.COMPLETED, result.status());
        assertEquals(NOW, result.completedAt());
        assertEquals(NOW, sender.getLastTradeCompletedAt());
        assertEquals(NOW, recipient.getLastTradeCompletedAt());
        assertEquals(1, senderOffered.getQuantity());
        assertEquals(0, senderOffered.getReservedQuantity());
        assertEquals(3, senderRequested.getQuantity());
        assertEquals(2, recipientOffered.getQuantity());
        assertEquals(1, recipientRequested.getQuantity());
        verify(deckCardRepository, times(2)).findActiveByUserIdAndCardIdAndDeckTypeForUpdate(
                any(), anyLong(), anyCollection(), eq(DeckType.CUSTOM)
        );
        verify(tradeRepository).flush();
    }

    @Test
    void acceptProposalRejectsAUserOtherThanTheDesignatedRecipient() {
        Trade trade = pendingTrade(NOW.plus(Duration.ofHours(1)));
        when(tradeRepository.findByIdForUpdateWithDetails(TRADE_ID)).thenReturn(Optional.of(trade));

        assertThrows(
                AccessDeniedException.class,
                () -> tradeService.acceptProposal(THIRD_USER_ID, TRADE_ID)
        );
        verify(userRepository, never()).findByIdForUpdate(any());
    }

    @Test
    void acceptProposalRejectsWhenFriendshipWasRemovedAfterCreation() {
        Trade trade = pendingTrade(NOW.plus(Duration.ofHours(1)));
        when(tradeRepository.findByIdForUpdateWithDetails(TRADE_ID)).thenReturn(Optional.of(trade));
        arrangeLockedUsers();
        when(friendshipRepository.findByFirstUserIdAndSecondUserIdAndStatusForUpdate(
                any(), any(), eq(FriendshipStatus.ACCEPTED)
        )).thenReturn(Optional.empty());

        assertThrows(
                ResourceConflictException.class,
                () -> tradeService.acceptProposal(RECIPIENT_ID, TRADE_ID)
        );
        verify(userCardRepository, never()).findAllByUserIdInAndCardIdInForUpdate(anyCollection(), anyCollection());
    }

    @Test
    void acceptProposalRejectsWhenEitherParticipantIsInsideCooldown() {
        Trade trade = pendingTrade(NOW.plus(Duration.ofHours(1)));
        sender.setLastTradeCompletedAt(NOW.minus(Duration.ofHours(47)));
        when(tradeRepository.findByIdForUpdateWithDetails(TRADE_ID)).thenReturn(Optional.of(trade));
        arrangeLockedUsers();
        arrangeAcceptedFriendship();
        when(matchRepository.countCompletedMatchesByParticipantId(SENDER_ID)).thenReturn(10L);

        assertThrows(
                ResourceConflictException.class,
                () -> tradeService.acceptProposal(RECIPIENT_ID, TRADE_ID)
        );
        verify(userCardRepository, never()).findAllByUserIdInAndCardIdInForUpdate(anyCollection(), anyCollection());
    }

    @Test
    void acceptProposalReconcilesOnlyCustomDecksAndNeverArchivesStarterDecks() {
        Trade trade = pendingTrade(NOW.plus(Duration.ofHours(1)));
        UserCard senderOffered = userCard(sender, offeredCard, 1, 1);
        UserCard senderRequested = userCard(sender, requestedCard, 1, 0);
        UserCard recipientOffered = userCard(recipient, offeredCard, 1, 0);
        UserCard recipientRequested = userCard(recipient, requestedCard, 1, 0);
        arrangeAcceptance(trade, List.of(senderOffered, senderRequested, recipientOffered, recipientRequested));
        Deck activeDeck = Deck.builder().status(DeckStatus.READY).build();
        DeckCard activeDeckCard = DeckCard.builder().deck(activeDeck).quantity(1).build();
        Deck starterDeck = Deck.builder()
                .status(DeckStatus.READY)
                .deckType(DeckType.STARTER)
                .build();
        DeckCard starterDeckCard = DeckCard.builder().deck(starterDeck).quantity(3).build();
        when(deckCardRepository.findActiveByUserIdAndCardIdAndDeckTypeForUpdate(
                any(), anyLong(), anyCollection(), eq(DeckType.CUSTOM)
        ))
                .thenReturn(List.of(activeDeckCard))
                .thenReturn(List.of());

        tradeService.acceptProposal(RECIPIENT_ID, TRADE_ID);

        assertEquals(TradeStatus.COMPLETED, trade.getStatus());
        assertEquals(DeckStatus.ARCHIVED, activeDeck.getStatus());
        assertEquals(DeckStatus.READY, starterDeck.getStatus());
        assertEquals(3, starterDeckCard.getQuantity());
        verify(deckCardRepository).deleteAll(List.of(activeDeckCard));
        verify(deckCardRepository, never()).deleteAll(List.of(starterDeckCard));
    }

    @Test
    void acceptProposalRejectsWhenRequestedCardHasNoUnreservedCopy() {
        Trade trade = pendingTrade(NOW.plus(Duration.ofHours(1)));
        UserCard senderOffered = userCard(sender, offeredCard, 1, 1);
        UserCard unavailableRequested = userCard(recipient, requestedCard, 1, 1);
        when(tradeRepository.findByIdForUpdateWithDetails(TRADE_ID)).thenReturn(Optional.of(trade));
        arrangeLockedUsers();
        arrangeAcceptedFriendship();
        arrangeEligibleParticipants();
        when(userCardRepository.findAllByUserIdInAndCardIdInForUpdate(anyCollection(), anyCollection()))
                .thenReturn(List.of(senderOffered, unavailableRequested));

        assertThrows(
                ResourceConflictException.class,
                () -> tradeService.acceptProposal(RECIPIENT_ID, TRADE_ID)
        );
        assertEquals(TradeStatus.PENDING, trade.getStatus());
        verify(deckCardRepository, never()).findActiveByUserIdAndCardIdAndDeckTypeForUpdate(
                any(), anyLong(), anyCollection(), eq(DeckType.CUSTOM)
        );
    }

    @Test
    void acceptProposalAtExactExpirationReleasesReservationWithoutTransferringCards() {
        Trade trade = pendingTrade(NOW);
        UserCard reservedOffered = userCard(sender, offeredCard, 1, 1);
        when(tradeRepository.findByIdForUpdateWithDetails(TRADE_ID)).thenReturn(Optional.of(trade));
        when(userCardRepository.findByUserIdAndCardIdForUpdate(SENDER_ID, OFFERED_CARD_ID))
                .thenReturn(Optional.of(reservedOffered));

        assertThrows(
                ResourceConflictException.class,
                () -> tradeService.acceptProposal(RECIPIENT_ID, TRADE_ID)
        );

        assertEquals(TradeStatus.EXPIRED, trade.getStatus());
        assertEquals(0, reservedOffered.getReservedQuantity());
        verify(userCardRepository, never()).findAllByUserIdInAndCardIdInForUpdate(anyCollection(), anyCollection());
    }

    @Test
    void rejectProposalReleasesTheReservationWithoutStartingCooldown() {
        Trade trade = pendingTrade(NOW.plus(Duration.ofHours(1)));
        UserCard reservedOffered = userCard(sender, offeredCard, 1, 1);
        when(tradeRepository.findByIdForUpdateWithDetails(TRADE_ID)).thenReturn(Optional.of(trade));
        when(userCardRepository.findByUserIdAndCardIdForUpdate(SENDER_ID, OFFERED_CARD_ID))
                .thenReturn(Optional.of(reservedOffered));

        TradeResponse response = tradeService.rejectProposal(RECIPIENT_ID, TRADE_ID);

        assertEquals(TradeStatus.REJECTED, response.status());
        assertEquals(0, reservedOffered.getReservedQuantity());
        assertEquals(null, sender.getLastTradeCompletedAt());
        assertEquals(null, recipient.getLastTradeCompletedAt());
    }

    @Test
    void cancelProposalRejectsAnyoneOtherThanTheSender() {
        Trade trade = pendingTrade(NOW.plus(Duration.ofHours(1)));
        when(tradeRepository.findByIdForUpdateWithDetails(TRADE_ID)).thenReturn(Optional.of(trade));

        assertThrows(
                AccessDeniedException.class,
                () -> tradeService.cancelProposal(RECIPIENT_ID, TRADE_ID)
        );
        verify(userCardRepository, never()).findByUserIdAndCardIdForUpdate(any(), anyLong());
    }

    @Test
    void cancelProposalReleasesReservationWithoutStartingCooldown() {
        Trade trade = pendingTrade(NOW.plus(Duration.ofHours(1)));
        UserCard reservedOffered = userCard(sender, offeredCard, 1, 1);
        when(tradeRepository.findByIdForUpdateWithDetails(TRADE_ID)).thenReturn(Optional.of(trade));
        when(userCardRepository.findByUserIdAndCardIdForUpdate(SENDER_ID, OFFERED_CARD_ID))
                .thenReturn(Optional.of(reservedOffered));

        TradeResponse response = tradeService.cancelProposal(SENDER_ID, TRADE_ID);

        assertEquals(TradeStatus.CANCELLED, response.status());
        assertEquals(0, reservedOffered.getReservedQuantity());
        assertEquals(null, sender.getLastTradeCompletedAt());
        assertEquals(null, recipient.getLastTradeCompletedAt());
    }

    @Test
    void cooldownAllowsTradingAtTheExactFortyEightHourBoundary() {
        sender.setLastTradeCompletedAt(NOW.minus(Duration.ofHours(48)));
        when(userRepository.findByIdForUpdate(SENDER_ID)).thenReturn(Optional.of(sender));
        when(tradeRepository.findAllBySenderUser_IdAndStatusAndExpiresAtLessThanEqualForUpdate(
                eq(SENDER_ID), eq(TradeStatus.PENDING), eq(NOW)
        )).thenReturn(List.of());
        when(matchRepository.countCompletedMatchesByParticipantId(SENDER_ID)).thenReturn(10L);
        when(tradeRepository.existsBySenderUser_IdAndStatus(SENDER_ID, TradeStatus.PENDING)).thenReturn(false);

        TradingEligibilityResponse eligibility = tradeService.getEligibility(SENDER_ID);

        assertTrue(eligibility.tradingUnlocked());
        assertFalse(eligibility.cooldownActive());
        assertEquals(NOW, eligibility.nextEligibleAt());
        assertTrue(eligibility.canCreateProposal());
    }

    @Test
    void requestedCardAvailabilityIsTrueWhenRecipientOwnsAnUnreservedCopy() {
        Trade trade = pendingTrade(NOW.plus(Duration.ofHours(1)));
        UserCard requested = userCard(recipient, requestedCard, 1, 0);
        when(tradeRepository.findByIdForUpdateWithDetails(TRADE_ID)).thenReturn(Optional.of(trade));
        when(userCardRepository.findByUserIdAndCardIdForUpdate(RECIPIENT_ID, REQUESTED_CARD_ID))
                .thenReturn(Optional.of(requested));

        RequestedCardAvailabilityResponse response = tradeService.getRequestedCardAvailability(
                RECIPIENT_ID,
                TRADE_ID
        );

        assertTrue(response.available());
    }

    @Test
    void requestedCardAvailabilityIsFalseWhenRecipientDoesNotOwnTheCard() {
        Trade trade = pendingTrade(NOW.plus(Duration.ofHours(1)));
        when(tradeRepository.findByIdForUpdateWithDetails(TRADE_ID)).thenReturn(Optional.of(trade));
        when(userCardRepository.findByUserIdAndCardIdForUpdate(RECIPIENT_ID, REQUESTED_CARD_ID))
                .thenReturn(Optional.empty());

        RequestedCardAvailabilityResponse response = tradeService.getRequestedCardAvailability(
                RECIPIENT_ID,
                TRADE_ID
        );

        assertFalse(response.available());
    }

    @Test
    void requestedCardAvailabilityIsFalseWhenEveryCopyIsReserved() {
        Trade trade = pendingTrade(NOW.plus(Duration.ofHours(1)));
        UserCard requested = userCard(recipient, requestedCard, 2, 2);
        when(tradeRepository.findByIdForUpdateWithDetails(TRADE_ID)).thenReturn(Optional.of(trade));
        when(userCardRepository.findByUserIdAndCardIdForUpdate(RECIPIENT_ID, REQUESTED_CARD_ID))
                .thenReturn(Optional.of(requested));

        RequestedCardAvailabilityResponse response = tradeService.getRequestedCardAvailability(
                RECIPIENT_ID,
                TRADE_ID
        );

        assertFalse(response.available());
    }

    @Test
    void requestedCardAvailabilityRejectsAUserOtherThanTheDesignatedRecipient() {
        Trade trade = pendingTrade(NOW.plus(Duration.ofHours(1)));
        when(tradeRepository.findByIdForUpdateWithDetails(TRADE_ID)).thenReturn(Optional.of(trade));

        assertThrows(
                AccessDeniedException.class,
                () -> tradeService.getRequestedCardAvailability(THIRD_USER_ID, TRADE_ID)
        );

        verify(userCardRepository, never()).findByUserIdAndCardIdForUpdate(any(), anyLong());
    }

    @Test
    void requestedCardAvailabilityExpiresDueProposalAndReturnsFalse() {
        Trade trade = pendingTrade(NOW);
        UserCard reservedOffered = userCard(sender, offeredCard, 1, 1);
        when(tradeRepository.findByIdForUpdateWithDetails(TRADE_ID)).thenReturn(Optional.of(trade));
        when(userCardRepository.findByUserIdAndCardIdForUpdate(SENDER_ID, OFFERED_CARD_ID))
                .thenReturn(Optional.of(reservedOffered));

        RequestedCardAvailabilityResponse response = tradeService.getRequestedCardAvailability(
                RECIPIENT_ID,
                TRADE_ID
        );

        assertFalse(response.available());
        assertEquals(TradeStatus.EXPIRED, trade.getStatus());
        assertEquals(0, reservedOffered.getReservedQuantity());
        verify(userCardRepository, never()).findByUserIdAndCardIdForUpdate(RECIPIENT_ID, REQUESTED_CARD_ID);
    }

    @Test
    void expirationIsIdempotentAndDoesNotReleaseReservationTwice() {
        Trade trade = pendingTrade(NOW);
        UserCard reservedOffered = userCard(sender, offeredCard, 1, 1);
        when(tradeRepository.findAllByStatusAndExpiresAtLessThanEqualForUpdate(TradeStatus.PENDING, NOW))
                .thenReturn(List.of(trade));
        when(userCardRepository.findByUserIdAndCardIdForUpdate(SENDER_ID, OFFERED_CARD_ID))
                .thenReturn(Optional.of(reservedOffered));

        int firstExpirationCount = tradeService.expirePendingTrades();
        int secondExpirationCount = tradeService.expirePendingTrades();

        assertEquals(1, firstExpirationCount);
        assertEquals(0, secondExpirationCount);
        assertEquals(TradeStatus.EXPIRED, trade.getStatus());
        assertEquals(0, reservedOffered.getReservedQuantity());
        verify(userCardRepository, times(1)).findByUserIdAndCardIdForUpdate(SENDER_ID, OFFERED_CARD_ID);
    }

    @Test
    void aCompletedProposalCannotBeAcceptedTwice() {
        Trade trade = pendingTrade(NOW.plus(Duration.ofHours(1)));
        UserCard senderOffered = userCard(sender, offeredCard, 2, 1);
        UserCard senderRequested = userCard(sender, requestedCard, 1, 0);
        UserCard recipientOffered = userCard(recipient, offeredCard, 1, 0);
        UserCard recipientRequested = userCard(recipient, requestedCard, 2, 0);
        arrangeAcceptance(trade, List.of(senderOffered, senderRequested, recipientOffered, recipientRequested));

        tradeService.acceptProposal(RECIPIENT_ID, TRADE_ID);
        ResourceConflictException exception = assertThrows(
                ResourceConflictException.class,
                () -> tradeService.acceptProposal(RECIPIENT_ID, TRADE_ID)
        );

        assertTrue(exception.getMessage().contains("no longer pending"));
        verify(deckCardRepository, times(2)).findActiveByUserIdAndCardIdAndDeckTypeForUpdate(
                any(), anyLong(), anyCollection(), eq(DeckType.CUSTOM)
        );
    }

    private void arrangeCreateHappyPath() {
        arrangeLockedUsers();
        when(tradeRepository.findAllBySenderUser_IdAndStatusAndExpiresAtLessThanEqualForUpdate(
                eq(SENDER_ID), eq(TradeStatus.PENDING), eq(NOW)
        )).thenReturn(List.of());
        arrangeAcceptedFriendship();
        arrangeEligibleParticipants();
        when(tradeRepository.existsBySenderUser_IdAndStatus(SENDER_ID, TradeStatus.PENDING)).thenReturn(false);
        when(cardRepository.findById(OFFERED_CARD_ID)).thenReturn(Optional.of(offeredCard));
        when(cardRepository.findById(REQUESTED_CARD_ID)).thenReturn(Optional.of(requestedCard));
    }

    private void arrangeLockedUsers() {
        when(userRepository.findByIdForUpdate(SENDER_ID)).thenReturn(Optional.of(sender));
        when(userRepository.findByIdForUpdate(RECIPIENT_ID)).thenReturn(Optional.of(recipient));
    }

    private void arrangeAcceptedFriendship() {
        when(friendshipRepository.findByFirstUserIdAndSecondUserIdAndStatusForUpdate(
                any(), any(), eq(FriendshipStatus.ACCEPTED)
        )).thenReturn(Optional.of(friendship));
    }

    private void arrangeEligibleParticipants() {
        when(matchRepository.countCompletedMatchesByParticipantId(SENDER_ID)).thenReturn(10L);
        when(matchRepository.countCompletedMatchesByParticipantId(RECIPIENT_ID)).thenReturn(10L);
    }

    private void arrangeAcceptance(Trade trade, List<UserCard> collectionCards) {
        when(tradeRepository.findByIdForUpdateWithDetails(TRADE_ID)).thenReturn(Optional.of(trade));
        arrangeLockedUsers();
        arrangeAcceptedFriendship();
        arrangeEligibleParticipants();
        when(userCardRepository.findAllByUserIdInAndCardIdInForUpdate(anyCollection(), anyCollection()))
                .thenReturn(collectionCards);
        lenient().when(deckCardRepository.findActiveByUserIdAndCardIdAndDeckTypeForUpdate(
                any(), anyLong(), anyCollection(), eq(DeckType.CUSTOM)
        ))
                .thenReturn(List.of());
    }

    private Trade pendingTrade(Instant expiresAt) {
        return Trade.builder()
                .id(TRADE_ID)
                .friendship(friendship)
                .senderUser(sender)
                .recipientUser(recipient)
                .offeredCard(offeredCard)
                .requestedCard(requestedCard)
                .status(TradeStatus.PENDING)
                .createdAt(NOW.minus(Duration.ofHours(1)))
                .updatedAt(NOW.minus(Duration.ofHours(1)))
                .expiresAt(expiresAt)
                .build();
    }

    private User user(UUID id, String username) {
        return User.builder()
                .id(id)
                .username(username)
                .email(username + "@example.test")
                .password("hash")
                .accountStatus(AccountStatus.ACTIVE)
                .build();
    }

    private Card card(long id, TierCode tierCode) {
        Tier tier = Tier.builder()
                .code(tierCode)
                .nameIt(tierCode.name())
                .nameEn(tierCode.name())
                .level(tierCode.ordinal() + 1)
                .build();
        return Card.builder()
                .id(id)
                .code("CARD_" + id)
                .nameIt("Card " + id)
                .nameEn("Card " + id)
                .attack((byte) 1)
                .defense((byte) 1)
                .playCost((byte) 1)
                .tier(tier)
                .active(true)
                .build();
    }

    private UserCard userCard(User owner, Card card, int quantity, int reservedQuantity) {
        return UserCard.builder()
                .id(new UserCardId(owner.getId(), card.getId()))
                .user(owner)
                .card(card)
                .quantity(quantity)
                .reservedQuantity(reservedQuantity)
                .build();
    }
}
