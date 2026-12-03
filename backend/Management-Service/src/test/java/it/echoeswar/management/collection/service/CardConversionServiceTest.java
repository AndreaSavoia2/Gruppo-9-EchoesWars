package it.echoeswar.management.collection.service;

import it.echoeswar.management.catalog.entity.Card;
import it.echoeswar.management.catalog.entity.Tier;
import it.echoeswar.management.catalog.enumerated.TierCode;
import it.echoeswar.management.collection.entity.UserCard;
import it.echoeswar.management.collection.entity.UserCardId;
import it.echoeswar.management.collection.payload.response.CardConversionResponse;
import it.echoeswar.management.collection.repository.UserCardRepository;
import it.echoeswar.management.common.exception.ResourceConflictException;
import it.echoeswar.management.credit.entity.CreditTransaction;
import it.echoeswar.management.credit.entity.CreditWallet;
import it.echoeswar.management.credit.enumerated.TransactionType;
import it.echoeswar.management.credit.repository.CreditTransactionRepository;
import it.echoeswar.management.credit.repository.CreditWalletRepository;
import it.echoeswar.management.deck.entity.DeckCard;
import it.echoeswar.management.deck.enumerated.DeckType;
import it.echoeswar.management.deck.repository.DeckCardRepository;
import it.echoeswar.management.user.entity.User;
import it.echoeswar.management.user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.lenient;

@ExtendWith(MockitoExtension.class)
class CardConversionServiceTest {

    private static final UUID USER_ID = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private static final long CARD_ID = 42L;

    @Mock
    private CreditWalletRepository creditWalletRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private UserCardRepository userCardRepository;
    @Mock
    private DeckCardRepository deckCardRepository;
    @Mock
    private CreditTransactionRepository creditTransactionRepository;
    @Captor
    private ArgumentCaptor<CreditTransaction> transactionCaptor;

    private CardConversionService cardConversionService;
    private User user;
    private CreditWallet wallet;

    @BeforeEach
    void setUp() {
        cardConversionService = new CardConversionService(
                creditWalletRepository,
                userRepository,
                userCardRepository,
                deckCardRepository,
                creditTransactionRepository
        );
        ReflectionTestUtils.setField(cardConversionService, "copiesPerConversion", 10);
        user = User.builder().id(USER_ID).username("player").build();
        wallet = CreditWallet.builder().id(7L).user(user).balance(100L).build();

        when(creditWalletRepository.findByUserIdForUpdate(USER_ID)).thenReturn(Optional.of(wallet));
        when(userRepository.findByIdForUpdate(USER_ID)).thenReturn(Optional.of(user));
        lenient().when(deckCardRepository.findActiveByUserIdAndCardIdAndDeckTypeForUpdate(
                eq(USER_ID),
                eq(CARD_ID),
                anyCollection(),
                eq(DeckType.CUSTOM)
        )).thenReturn(List.of());
    }

    @Test
    void convertDuplicatesIgnoresStarterDecksAndConsumesOnlyCollectionDuplicates() {
        UserCard userCard = userCard(TierCode.COMMON, 12, 1);
        when(userCardRepository.findByUserIdAndCardIdForUpdate(USER_ID, CARD_ID))
                .thenReturn(Optional.of(userCard));

        CardConversionResponse response = cardConversionService.convertDuplicates(USER_ID, CARD_ID);

        assertEquals(10, response.convertedQuantity());
        assertEquals(5L, response.creditsEarned());
        assertEquals(2, response.remainingQuantity());
        assertEquals(105L, response.creditBalance());
        assertEquals(2, userCard.getQuantity());
        assertEquals(1, userCard.getReservedQuantity());
        assertEquals(105L, wallet.getBalance());
        verify(deckCardRepository).findActiveByUserIdAndCardIdAndDeckTypeForUpdate(
                eq(USER_ID),
                eq(CARD_ID),
                anyCollection(),
                eq(DeckType.CUSTOM)
        );
        verify(creditTransactionRepository).saveAndFlush(transactionCaptor.capture());
        assertEquals(5L, transactionCaptor.getValue().getAmount());
        assertEquals(TransactionType.CONVERSION_CARDs, transactionCaptor.getValue().getTransactionType());
    }

    @Test
    void convertDuplicatesAwardsRareRate() {
        UserCard userCard = userCard(TierCode.RARE, 10, 0);
        when(userCardRepository.findByUserIdAndCardIdForUpdate(USER_ID, CARD_ID))
                .thenReturn(Optional.of(userCard));

        CardConversionResponse response = cardConversionService.convertDuplicates(USER_ID, CARD_ID);

        assertEquals(10L, response.creditsEarned());
        assertEquals(110L, response.creditBalance());
        verify(userCardRepository).delete(userCard);
    }

    @Test
    void convertDuplicatesAwardsLegendaryRate() {
        UserCard userCard = userCard(TierCode.LEGENDARY, 11, 0);
        when(userCardRepository.findByUserIdAndCardIdForUpdate(USER_ID, CARD_ID))
                .thenReturn(Optional.of(userCard));

        CardConversionResponse response = cardConversionService.convertDuplicates(USER_ID, CARD_ID);

        assertEquals(300L, response.creditsEarned());
        assertEquals(400L, response.creditBalance());
        assertEquals(1, userCard.getQuantity());
    }

    @Test
    void convertDuplicatesRejectsCardUsedInAnActiveDeck() {
        UserCard userCard = userCard(TierCode.COMMON, 10, 0);
        when(userCardRepository.findByUserIdAndCardIdForUpdate(USER_ID, CARD_ID))
                .thenReturn(Optional.of(userCard));
        when(deckCardRepository.findActiveByUserIdAndCardIdAndDeckTypeForUpdate(
                eq(USER_ID),
                eq(CARD_ID),
                anyCollection(),
                eq(DeckType.CUSTOM)
        )).thenReturn(List.of(org.mockito.Mockito.mock(DeckCard.class)));

        assertThrows(
                ResourceConflictException.class,
                () -> cardConversionService.convertDuplicates(USER_ID, CARD_ID)
        );

        assertEquals(10, userCard.getQuantity());
        assertEquals(100L, wallet.getBalance());
        verify(creditTransactionRepository, never()).saveAndFlush(any());
    }

    @Test
    void convertDuplicatesRejectsWhenTenUnreservedCopiesAreNotAvailable() {
        UserCard userCard = userCard(TierCode.RARE, 10, 1);
        when(userCardRepository.findByUserIdAndCardIdForUpdate(USER_ID, CARD_ID))
                .thenReturn(Optional.of(userCard));

        assertThrows(
                ResourceConflictException.class,
                () -> cardConversionService.convertDuplicates(USER_ID, CARD_ID)
        );

        assertEquals(10, userCard.getQuantity());
        assertEquals(1, userCard.getReservedQuantity());
        assertEquals(100L, wallet.getBalance());
        verify(creditTransactionRepository, never()).saveAndFlush(any());
    }

    @Test
    void convertDuplicatesRejectsWhenTheCardIsNotInTheCollection() {
        when(userCardRepository.findByUserIdAndCardIdForUpdate(USER_ID, CARD_ID))
                .thenReturn(Optional.empty());

        assertThrows(
                ResourceConflictException.class,
                () -> cardConversionService.convertDuplicates(USER_ID, CARD_ID)
        );

        assertEquals(100L, wallet.getBalance());
        verify(deckCardRepository, never()).findActiveByUserIdAndCardIdAndDeckTypeForUpdate(
                eq(USER_ID),
                eq(CARD_ID),
                anyCollection(),
                eq(DeckType.CUSTOM)
        );
        verify(creditTransactionRepository, never()).saveAndFlush(any());
    }

    private UserCard userCard(TierCode tierCode, int quantity, int reservedQuantity) {
        Tier tier = Tier.builder().code(tierCode).build();
        Card card = Card.builder().id(CARD_ID).tier(tier).build();
        return UserCard.builder()
                .id(new UserCardId(USER_ID, CARD_ID))
                .user(user)
                .card(card)
                .quantity(quantity)
                .reservedQuantity(reservedQuantity)
                .build();
    }
}
