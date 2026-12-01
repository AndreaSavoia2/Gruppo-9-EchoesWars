package it.echoeswar.management.social.repository;

import it.echoeswar.management.social.entity.Trade;
import it.echoeswar.management.social.enumerated.TradeStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Provides persistence operations for card-trade proposals between friends.
 */
public interface TradeRepository extends JpaRepository<Trade, Long> {

    /** Locks a proposal and loads the related data required by a state transition. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            select trade
            from Trade trade
            join fetch trade.friendship
            join fetch trade.senderUser
            join fetch trade.recipientUser
            join fetch trade.offeredCard offeredCard
            join fetch offeredCard.tier
            left join fetch trade.requestedCard requestedCard
            left join fetch requestedCard.tier
            where trade.id = :tradeId
            """)
    Optional<Trade> findByIdForUpdateWithDetails(@Param("tradeId") Long tradeId);

    /** Database partial index remains the concurrent backstop for this predicate. */
    boolean existsBySenderUser_IdAndStatus(UUID senderUserId, TradeStatus status);

    /**
     * Determines whether a friendship still has an actionable trade proposal.
     *
     * <p>Friendship removal holds the corresponding friendship-row lock before calling this
     * predicate, which prevents a new proposal from being created for that relationship while
     * the check is performed.</p>
     */
    boolean existsByFriendship_IdAndStatus(Long friendshipId, TradeStatus status);

    /** Returns every proposal involving the authenticated user. */
    @EntityGraph(attributePaths = {
            "senderUser",
            "recipientUser",
            "offeredCard",
            "offeredCard.tier",
            "requestedCard",
            "requestedCard.tier"
    })
    @Query("""
            select trade
            from Trade trade
            where trade.senderUser.id = :senderUserId
               or trade.recipientUser.id = :recipientUserId
            """)
    Page<Trade> findAllBySenderUser_IdOrRecipientUser_Id(
            @Param("senderUserId") UUID senderUserId,
            @Param("recipientUserId") UUID recipientUserId,
            Pageable pageable
    );

    /** Returns personal proposals in a requested lifecycle state. */
    @EntityGraph(attributePaths = {
            "senderUser",
            "recipientUser",
            "offeredCard",
            "offeredCard.tier",
            "requestedCard",
            "requestedCard.tier"
    })
    @Query("""
            select trade
            from Trade trade
            where (trade.senderUser.id = :senderUserId
                   or trade.recipientUser.id = :recipientUserId)
              and trade.status = :status
            """)
    Page<Trade> findAllBySenderUser_IdOrRecipientUser_IdAndStatus(
            @Param("senderUserId") UUID senderUserId,
            @Param("recipientUserId") UUID recipientUserId,
            @Param("status") TradeStatus status,
            Pageable pageable
    );

    /** Returns proposals awaiting a decision from one recipient, newest first. */
    @EntityGraph(attributePaths = {
            "senderUser",
            "recipientUser",
            "offeredCard",
            "offeredCard.tier",
            "requestedCard",
            "requestedCard.tier"
    })
    List<Trade> findAllByRecipientUser_IdAndStatusOrderByCreatedAtDesc(
            UUID recipientUserId,
            TradeStatus status
    );

    /** Returns a sender's proposals in one state, newest first. */
    @EntityGraph(attributePaths = {
            "senderUser",
            "recipientUser",
            "offeredCard",
            "offeredCard.tier",
            "requestedCard",
            "requestedCard.tier"
    })
    List<Trade> findAllBySenderUser_IdAndStatusOrderByCreatedAtDesc(
            UUID senderUserId,
            TradeStatus status
    );

    /** Locks all pending rows whose deadline is at or before the supplied instant. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            select trade
            from Trade trade
            join fetch trade.senderUser
            join fetch trade.offeredCard
            where trade.status = :status
              and trade.expiresAt <= :now
            order by trade.expiresAt, trade.id
            """)
    List<Trade> findAllByStatusAndExpiresAtLessThanEqualForUpdate(
            @Param("status") TradeStatus status,
            @Param("now") Instant now
    );

    /** Locks a sender's expired pending proposals before a new proposal is persisted. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            select trade
            from Trade trade
            join fetch trade.senderUser
            join fetch trade.offeredCard
            where trade.senderUser.id = :senderUserId
              and trade.status = :status
              and trade.expiresAt <= :now
            order by trade.expiresAt, trade.id
            """)
    List<Trade> findAllBySenderUser_IdAndStatusAndExpiresAtLessThanEqualForUpdate(
            @Param("senderUserId") UUID senderUserId,
            @Param("status") TradeStatus status,
            @Param("now") Instant now
    );
}
