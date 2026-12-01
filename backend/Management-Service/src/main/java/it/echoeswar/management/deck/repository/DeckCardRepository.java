package it.echoeswar.management.deck.repository;

import it.echoeswar.management.deck.entity.DeckCard;
import it.echoeswar.management.deck.entity.DeckCardId;
import it.echoeswar.management.deck.enumerated.DeckStatus;
import it.echoeswar.management.deck.enumerated.DeckType;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface DeckCardRepository extends JpaRepository<DeckCard, DeckCardId> {

    /**
     * Loads each distinct deck-card row together with all card data required by {@code CardResponse}.
     */
    @Query("""
            SELECT deckCard
            FROM DeckCard deckCard
            JOIN FETCH deckCard.card card
            JOIN FETCH card.faction
            JOIN FETCH card.school
            JOIN FETCH card.tier
            LEFT JOIN FETCH card.effect
            WHERE deckCard.deck.id = :deckId
            ORDER BY card.id
    """)
    List<DeckCard> findAllByDeckIdWithCardDetails(@Param("deckId") long deckId);

    /**
     * Locks active deck entries for a collection card before a completed trade reduces that
     * collection. The stable deck-id order makes the lock order deterministic when a trade
     * affects both participants.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            select deckCard
            from DeckCard deckCard
            join fetch deckCard.deck deck
            where deck.user.id = :userId
              and deck.deletedAt is null
              and deck.status in :statuses
              and deckCard.card.id = :cardId
              and deck.deckType = :deckType
            order by deck.id
            """)
    List<DeckCard> findActiveByUserIdAndCardIdAndDeckTypeForUpdate(
            @Param("userId") UUID userId,
            @Param("cardId") long cardId,
            @Param("statuses") Collection<DeckStatus> statuses,
            @Param("deckType") DeckType deckType
    );

    /**
     * Collection-changing flows must reconcile only custom decks. Starter cards are not owned
     * through UserCard and are permanently unaffected by trades or conversions.
     */
    default List<DeckCard> findActiveByUserIdAndCardIdForUpdate(
            UUID userId,
            long cardId,
            Collection<DeckStatus> statuses
    ) {
        return findActiveByUserIdAndCardIdAndDeckTypeForUpdate(
                userId,
                cardId,
                statuses,
                DeckType.CUSTOM
        );
    }

    /**
     * Deletes the current composition before saving the already validated replacement.
     */
    @Modifying
    @Query("DELETE FROM DeckCard deckCard WHERE deckCard.deck.id = :deckId")
    void deleteAllByDeckId(@Param("deckId") long deckId);
}
