package it.echoeswar.management.collection.repository;

import it.echoeswar.management.collection.entity.UserCard;
import it.echoeswar.management.collection.entity.UserCardId;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface UserCardRepository extends JpaRepository<UserCard, UserCardId> {

    @EntityGraph(
            type = EntityGraph.EntityGraphType.FETCH,
            attributePaths = {"card","card.faction", "card.school", "card.tier"}
    )
    Page<UserCard> findAllByUserId(UUID userId, Pageable pageable);

    /**
     * Loads the collection entries needed to assemble a deck, including the card faction used
     * by the deck-rule validation.
     */
    @EntityGraph(
            type = EntityGraph.EntityGraphType.FETCH,
            attributePaths = {"card", "card.faction"}
    )
    List<UserCard> findAllByUserIdAndCardIdIn(UUID userId, Collection<Long> cardIds);

    /** Counts distinct catalog cards with at least one copy currently owned by the user. */
    @Query("""
            select count(userCard)
            from UserCard userCard
            where userCard.user.id = :userId
              and userCard.quantity > 0
            """)
    long countDistinctCardsByUserId(@Param("userId") UUID userId);

    /**
     * Locks all collection rows needed by a deck mutation in ascending card order.
     *
     * <p>Deck creation and updates use this variant so a pending trade cannot reserve a
     * copy between availability validation and persistence.</p>
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            select userCard
            from UserCard userCard
            join fetch userCard.card card
            join fetch card.faction
            where userCard.user.id = :userId
              and card.id in :cardIds
            order by card.id
            """)
    List<UserCard> findAllByUserIdAndCardIdInForUpdate(
            @Param("userId") UUID userId,
            @Param("cardIds") Collection<Long> cardIds
    );

    /**
     * Locks one collection row while a reservation is created, released, or transferred.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            select userCard
            from UserCard userCard
            join fetch userCard.card card
            join fetch card.tier
            where userCard.user.id = :userId
              and card.id = :cardId
            """)
    Optional<UserCard> findByUserIdAndCardIdForUpdate(
            @Param("userId") UUID userId,
            @Param("cardId") long cardId
    );

    /**
     * Locks a deterministic cross-user/card set for an atomic card exchange.
     *
     * <p>The query is intentionally ordered by owner and card so all trading paths acquire
     * collection-row locks in the same order.</p>
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            select userCard
            from UserCard userCard
            join fetch userCard.card card
            join fetch card.tier
            where userCard.user.id in :userIds
              and card.id in :cardIds
            order by userCard.user.id, card.id
            """)
    List<UserCard> findAllByUserIdInAndCardIdInForUpdate(
            @Param("userIds") Collection<UUID> userIds,
            @Param("cardIds") Collection<Long> cardIds
    );

    /**
     * Adds copies of a card to the collection, creating the record if the user does not yet own it.
     *
     * <p>The UPSERT runs directly in PostgreSQL to avoid losing increments when openings happen
     * concurrently.</p>
     *
     * @param userId collection owner
     * @param cardId card to increment
     * @param quantity positive number of copies to add
     * @return number of rows created or updated
     */
    @Modifying(flushAutomatically = true)
    @Query(value = """
            insert into user_cards (user_id, card_id, quantity, reserved_quantity, created_at, updated_at)
            values (:userId, :cardId, :quantity, 0, localtimestamp(6), localtimestamp(6))
            on conflict (user_id, card_id)
            do update set quantity = user_cards.quantity + excluded.quantity,
                          updated_at = localtimestamp(6)
            """, nativeQuery = true)
    int incrementQuantity(
            @Param("userId") UUID userId,
            @Param("cardId") long cardId,
            @Param("quantity") int quantity
    );
}
