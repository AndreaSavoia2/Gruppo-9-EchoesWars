package it.echoeswar.management.social.repository;

import it.echoeswar.management.social.entity.Friendship;
import it.echoeswar.management.social.enumerated.FriendshipStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Provides persistence operations for canonical friendship pairs and friendship requests.
 */
public interface FriendshipRepository extends JpaRepository<Friendship, Long> {

    /**
     * Checks whether a relationship in one of the specified statuses already exists for the
     * user pair in the canonical order required by the {@code friendships} table.
     *
     * @param canonicalFirstUserId identifier of the first user in canonical order
     * @param canonicalSecondUserId identifier of the second user in canonical order
     * @param statuses statuses that prevent a new request
     * @return {@code true} when a matching friendship record exists for the pair
     */
    boolean existsByFirstUser_IdAndSecondUser_IdAndStatusIn(
            UUID canonicalFirstUserId,
            UUID canonicalSecondUserId,
            List<FriendshipStatus> statuses
    );

    /**
     * Loads the accepted friendship for a canonical user pair and locks it while a trade
     * revalidates the relationship. The lock serializes a trade transition with friendship
     * removal or another friendship state transition.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            select friendship
            from Friendship friendship
            where friendship.firstUser.id = :canonicalFirstUserId
              and friendship.secondUser.id = :canonicalSecondUserId
              and friendship.status = :status
            """)
    Optional<Friendship> findByFirstUserIdAndSecondUserIdAndStatusForUpdate(
            @Param("canonicalFirstUserId") UUID canonicalFirstUserId,
            @Param("canonicalSecondUserId") UUID canonicalSecondUserId,
            @Param("status") FriendshipStatus status
    );

    /**
     * Locks only the friendship row while an accepted relationship is removed.
     *
     * <p>The participants are intentionally left lazy here. Trade creation and acceptance lock
     * users before they lock the friendship, so locking joined user rows here could invert that
     * order and create a deadlock.</p>
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            select friendship
            from Friendship friendship
            where friendship.id = :friendshipId
            """)
    Optional<Friendship> findByIdForUpdate(@Param("friendshipId") Long friendshipId);

    /**
     * Loads and locks a friendship together with the users required to process a request transition.
     *
     * @param friendshipId identifier of the friendship to lock
     * @return the locked friendship and its participants, when it exists
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            select friendship
            from Friendship friendship
            join fetch friendship.firstUser
            join fetch friendship.secondUser
            join fetch friendship.requestedByUser
            where friendship.id = :friendshipId
            """)
    Optional<Friendship> findByIdForUpdateWithUsers(@Param("friendshipId") Long friendshipId);

    /**
     * Finds pending requests received by a user, regardless of that user's position
     * in the canonical friendship pair.
     *
     * @param recipientUserId identifier of the request recipient
     * @param status status required for the returned requests
     * @return matching friendship requests, ordered from newest to oldest
     */
    @Query("""
            select friendship
            from Friendship friendship
            join fetch friendship.requestedByUser requester
            where friendship.status = :status
              and requester.id <> :recipientUserId
              and (
                  friendship.firstUser.id = :recipientUserId
                  or friendship.secondUser.id = :recipientUserId
              )
            order by friendship.requestedAt desc, friendship.id desc
            """)
    List<Friendship> findReceivedRequestsByRecipientUserIdAndStatus(
            @Param("recipientUserId") UUID recipientUserId,
            @Param("status") FriendshipStatus status
    );

    /**
     * Finds accepted friendships involving a user, regardless of the user's position in the
     * canonical friendship pair. Both participants are fetched so callers can safely expose the
     * other user while Open Session in View is disabled.
     *
     * @param userId identifier of the friendship participant
     * @param status status required for the returned relationships
     * @return accepted friendships ordered from most recently accepted to oldest
     */
    @Query("""
            select friendship
            from Friendship friendship
            join fetch friendship.firstUser firstUser
            join fetch friendship.secondUser secondUser
            where friendship.status = :status
              and (
                  firstUser.id = :userId
                  or secondUser.id = :userId
              )
            order by friendship.acceptedAt desc, friendship.id desc
            """)
    List<Friendship> findByParticipantUserIdAndStatus(
            @Param("userId") UUID userId,
            @Param("status") FriendshipStatus status
    );
}
