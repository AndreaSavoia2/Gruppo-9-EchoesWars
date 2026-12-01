package it.echoeswar.management.game.repository;

import it.echoeswar.management.game.entity.MatchmakingRequest;
import it.echoeswar.management.game.enumerated.MatchmakingRequestStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Persistent access to the matchmaking queue.
 *
 * <p>Queue processing is serialized with a PostgreSQL transaction-scoped advisory lock and then
 * uses row locks when it claims the oldest request and its selected candidate. This combination
 * prevents two scheduler instances from creating the same match.</p>
 */
public interface MatchmakingSearchRepository extends JpaRepository<MatchmakingRequest, Long> {

    /**
     * Acquires a transactional PostgreSQL advisory lock to serialize queue schedulers.
     */
    @Query(value = "select pg_try_advisory_xact_lock(918273645)", nativeQuery = true)
    boolean tryAcquireQueueLock();

    /** Returns and locks the oldest still-valid request for queue processing. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<MatchmakingRequest> findFirstByStatusAndExpiresAtAfterOrderByCreatedAtAscIdAsc(
            MatchmakingRequestStatus status,
            LocalDateTime currentTime
    );

    /** Lists still-valid requests in FIFO order for candidate evaluation. */
    List<MatchmakingRequest> findAllByStatusAndExpiresAtAfterOrderByCreatedAtAscIdAsc(
            MatchmakingRequestStatus status,
            LocalDateTime currentTime
    );

    /** Loads and locks one request before changing its queue status. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            select request
            from MatchmakingRequest request
            where request.id = :requestId
            """)
    Optional<MatchmakingRequest> findByIdForUpdate(@Param("requestId") Long requestId);

    /** Finds the authenticated player's newest request in one of the visible states. */
    Optional<MatchmakingRequest> findFirstByUser_IdAndStatusInOrderByCreatedAtDesc(
            UUID userId,
            Collection<MatchmakingRequestStatus> statuses
    );

    /** Checks whether a player already has a request in the supplied state. */
    boolean existsByUser_IdAndStatus(UUID userId, MatchmakingRequestStatus status);

    /** Expires every SEARCHING request whose deadline has passed. */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            update MatchmakingRequest request
            set request.status = :expiredStatus,
                request.updatedAt = :currentTime
            where request.status = :searchingStatus
              and request.expiresAt <= :currentTime
            """)
    int expireSearchingRequests(
            @Param("searchingStatus") MatchmakingRequestStatus searchingStatus,
            @Param("expiredStatus") MatchmakingRequestStatus expiredStatus,
            @Param("currentTime") LocalDateTime currentTime
    );
}
