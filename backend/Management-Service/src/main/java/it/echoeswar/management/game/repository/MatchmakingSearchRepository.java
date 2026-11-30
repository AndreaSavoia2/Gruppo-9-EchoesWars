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
 */
public interface MatchmakingSearchRepository extends JpaRepository<MatchmakingRequest, Long> {

    /**
     * Acquires a transactional PostgreSQL advisory lock to serialize queue schedulers.
     */
    @Query(value = "select pg_try_advisory_xact_lock(918273645)", nativeQuery = true)
    boolean tryAcquireQueueLock();

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<MatchmakingRequest> findFirstByStatusAndExpiresAtAfterOrderByCreatedAtAscIdAsc(
            MatchmakingRequestStatus status,
            LocalDateTime currentTime
    );

    List<MatchmakingRequest> findAllByStatusAndExpiresAtAfterOrderByCreatedAtAscIdAsc(
            MatchmakingRequestStatus status,
            LocalDateTime currentTime
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            select request
            from MatchmakingRequest request
            where request.id = :requestId
            """)
    Optional<MatchmakingRequest> findByIdForUpdate(@Param("requestId") Long requestId);

    Optional<MatchmakingRequest> findFirstByUser_IdAndStatusInOrderByCreatedAtDesc(
            UUID userId,
            Collection<MatchmakingRequestStatus> statuses
    );

    boolean existsByUser_IdAndStatus(UUID userId, MatchmakingRequestStatus status);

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
