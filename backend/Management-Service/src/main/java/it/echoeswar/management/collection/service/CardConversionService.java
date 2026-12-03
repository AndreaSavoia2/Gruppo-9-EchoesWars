package it.echoeswar.management.collection.service;

import it.echoeswar.management.catalog.enumerated.TierCode;
import it.echoeswar.management.collection.entity.UserCard;
import it.echoeswar.management.collection.payload.response.CardConversionResponse;
import it.echoeswar.management.collection.repository.UserCardRepository;
import it.echoeswar.management.common.exception.ResourceConflictException;
import it.echoeswar.management.common.exception.ResourceNotFoundException;
import it.echoeswar.management.credit.entity.CreditTransaction;
import it.echoeswar.management.credit.entity.CreditWallet;
import it.echoeswar.management.credit.enumerated.TransactionType;
import it.echoeswar.management.credit.repository.CreditTransactionRepository;
import it.echoeswar.management.credit.repository.CreditWalletRepository;
import it.echoeswar.management.deck.entity.DeckCard;
import it.echoeswar.management.deck.enumerated.DeckStatus;
import it.echoeswar.management.deck.enumerated.DeckType;
import it.echoeswar.management.deck.repository.DeckCardRepository;
import it.echoeswar.management.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

/**
 * Converts fixed batches of duplicate cards into credits for their owner.
 */
@Service
@RequiredArgsConstructor
public class CardConversionService {

    @Value("${app.cards.copies-conversion}")
    private int copiesPerConversion;

    private static final List<DeckStatus> ACTIVE_DECK_STATUSES = List.of(
            DeckStatus.READY,
            DeckStatus.ARCHIVED
    );

    private final CreditWalletRepository creditWalletRepository;
    private final UserRepository userRepository;
    private final UserCardRepository userCardRepository;
    private final DeckCardRepository deckCardRepository;
    private final CreditTransactionRepository creditTransactionRepository;

    /**
     * Atomically destroys ten available copies of one card and records the matching credit grant.
     *
     * <p>The user is locked before the wallet and collection row. This is the same lock order used
     * by mission rewards and prevents a collection mutation from deadlocking with a mission update
     * that is completing in the same account.</p>
     *
     * @param userId authenticated collection owner
     * @param cardId card to convert
     * @return conversion outcome and the wallet balance after the grant
     */
    @Transactional
    public CardConversionResponse convertDuplicates(UUID userId, Long cardId) {
        if (userId == null) {
            throw new IllegalArgumentException("An authenticated user is required.");
        }
        if (cardId == null || cardId <= 0) {
            throw new IllegalArgumentException("The card identifier must be positive.");
        }

        userRepository.findByIdForUpdate(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", "id", userId));
        CreditWallet wallet = creditWalletRepository.findByUserIdForUpdate(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Credit wallet", "user id", userId));

        UserCard userCard = userCardRepository.findByUserIdAndCardIdForUpdate(userId, cardId)
                .orElseThrow(() -> new ResourceConflictException(
                        "You need at least 10 available copies of this card to convert it."
                ));

        List<DeckCard> activeDeckCards = deckCardRepository.findActiveByUserIdAndCardIdAndDeckTypeForUpdate(
                userId,
                cardId,
                ACTIVE_DECK_STATUSES,
                DeckType.CUSTOM
        );

        if (!activeDeckCards.isEmpty())
            throw new ResourceConflictException("Remove this card from every active custom deck before converting it.");

        int availableQuantity = userCard.getQuantity() - userCard.getReservedQuantity();
        if (availableQuantity < copiesPerConversion)
            throw new ResourceConflictException("You need at least 10 available copies of this card to convert it.");

        TierCode tierCode = userCard.getCard().getTier().getCode();
        long creditsEarned = creditsFor(tierCode);
        int remainingQuantity = userCard.getQuantity() - copiesPerConversion;
        if (remainingQuantity == 0)
            userCardRepository.delete(userCard);
        else
            userCard.setQuantity(remainingQuantity);

        long newBalance = Math.addExact(wallet.getBalance(), creditsEarned);
        wallet.setBalance(newBalance);
        creditTransactionRepository.saveAndFlush(
                CreditTransaction.builder()
                        .wallet(wallet)
                        .amount(creditsEarned)
                        // Keep the existing persisted enum constant for compatibility with history.
                        .transactionType(TransactionType.CONVERSION_CARDs)
                        .description(
                                "Converted " + copiesPerConversion + " " + tierCode
                                        + " copies of card " + cardId + "."
                        )
                        .build()
        );

        return CardConversionResponse.builder()
                .cardId(cardId)
                .convertedQuantity(copiesPerConversion)
                .creditsEarned(creditsEarned)
                .remainingQuantity(remainingQuantity)
                .creditBalance(newBalance)
                .build();
    }

    private long creditsFor(TierCode tierCode) {
        return switch (tierCode) {
            case COMMON -> 5L;
            case RARE -> 10L;
            case LEGENDARY -> 300L;
        };
    }
}
