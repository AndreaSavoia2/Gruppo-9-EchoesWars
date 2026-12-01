package it.echoeswar.management.deck.repository;

import it.echoeswar.management.deck.entity.Deck;
import it.echoeswar.management.deck.enumerated.DeckStatus;
import it.echoeswar.management.deck.enumerated.DeckType;
import it.echoeswar.management.deck.enumerated.StarterDeckCode;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface DeckRepository extends JpaRepository<Deck, Long> {

    /**
     * Counts non-deleted READY and ARCHIVED decks that occupy one of the owner's active deck slots.
     */
    long countByUserIdAndDeletedAtIsNullAndStatusIn(UUID userId, Collection<DeckStatus> statuses);

    /**
     * Counts decks of one kind for a user. Starter decks do not consume one of the custom-deck
     * slots, so the limit is deliberately applied to CUSTOM rows only.
     */
    long countByUserIdAndDeletedAtIsNullAndStatusInAndDeckType(
            UUID userId,
            Collection<DeckStatus> statuses,
            DeckType deckType
    );

    /**
     * Finds non-deleted decks owned by a user for the requested visible statuses.
     */
    List<Deck> findAllByUserIdAndDeletedAtIsNullAndStatusInOrderByCreatedAtDesc(
            UUID userId,
            Collection<DeckStatus> statuses
    );

    /**
     * Finds one visible deck only when it belongs to the requested user.
     *
     * <p>The rule is fetched because the detail response exposes its identifier and code.</p>
     */
    @EntityGraph(attributePaths = "deckRule")
    Optional<Deck> findByIdAndUserIdAndDeletedAtIsNullAndStatusIn(
            Long deckId,
            UUID userId,
            Collection<DeckStatus> statuses
    );

    /**
     * Lists the official, unowned starter templates seeded by Flyway.
     */
    @EntityGraph(attributePaths = "deckRule")
    List<Deck> findAllByUserIsNullAndDeckTypeAndDeletedAtIsNullOrderByStarterCodeAsc(
            DeckType deckType
    );

    /**
     * Resolves one official starter template. Personal starter decks always have an owner and
     * therefore cannot be returned by this lookup.
     */
    @EntityGraph(attributePaths = "deckRule")
    Optional<Deck> findByUserIsNullAndDeckTypeAndStarterCodeAndDeletedAtIsNull(
            DeckType deckType,
            StarterDeckCode starterCode
    );

    /**
     * A user may make their starter selection only once, including after any direct database
     * operation that might have changed the deck lifecycle state.
     */
    boolean existsByUserIdAndDeckType(UUID userId, DeckType deckType);

    /** Returns every custom deck ever created by the user, including archived or disabled rows. */
    List<Deck> findAllByUserIdAndDeckType(UUID userId, DeckType deckType);

    /**
     * Locks one playable deck while a match input snapshot is being created from it.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            select deck
            from Deck deck
            where deck.id = :deckId
              and deck.user.id = :userId
              and deck.deletedAt is null
              and deck.status = :status
            """)
    Optional<Deck> findPlayableByIdAndUserIdForUpdate(
            @Param("deckId") Long deckId,
            @Param("userId") UUID userId,
            @Param("status") DeckStatus status
    );

    /**
     * Checks whether a non-deleted deck owned by the user already uses the requested name.
     */
    boolean existsByUserIdAndNameAndDeletedAtIsNull(UUID userId, String name);

    /**
     * Custom-deck names are unique among custom decks only. A selected official starter may keep
     * its fixed name without preventing the player from using the same name for a custom deck.
     */
    boolean existsByUserIdAndNameAndDeletedAtIsNullAndDeckType(
            UUID userId,
            String name,
            DeckType deckType
    );

    /**
     * Checks whether another non-deleted deck owned by the same user already uses the requested name.
     */
    boolean existsByUserIdAndNameAndIdNotAndDeletedAtIsNull(UUID userId, String name, Long deckId);

    /**
     * Variant used by custom-deck updates; the current fixed starter name is never considered a
     * conflicting custom name.
     */
    boolean existsByUserIdAndNameAndIdNotAndDeletedAtIsNullAndDeckType(
            UUID userId,
            String name,
            Long deckId,
            DeckType deckType
    );
}
