package it.echoeswar.management.game.repository;

import it.echoeswar.management.game.entity.Challenge;
import it.echoeswar.management.game.enumerated.ChallengeStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Persistent access to challenges created by automatic matchmaking or friend invitations.
 *
 * <p>Queries fetch the associations required by response mapping because the application disables
 * Open Session in View. The update query is used at lifecycle boundaries where two concurrent
 * requests must not accept, reject, or cancel the same pending challenge.</p>
 */
public interface MatchmakingChallengeRepository extends JpaRepository<Challenge, Long> {

    /**
     * Loads a challenge and all associations needed for a participant response.
     *
     * @param challengeId challenge identifier
     * @return the challenge with users, decks, and rules loaded when it exists
     */
    @Query("""
            select distinct challenge
            from Challenge challenge
            join fetch challenge.challengerUser
            join fetch challenge.challengedUser
            join fetch challenge.challengerDeck
            left join fetch challenge.challengedDeck
            join fetch challenge.rulesVersion
            where challenge.id = :challengeId
            """)
    Optional<Challenge> findByIdWithDetails(@Param("challengeId") Long challengeId);

    /**
     * Locks a challenge while its pending state is transitioned.
     *
     * @param challengeId challenge identifier
     * @return the locked challenge with all associations needed by the transition
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            select challenge
            from Challenge challenge
            join fetch challenge.challengerUser
            join fetch challenge.challengedUser
            join fetch challenge.challengerDeck
            left join fetch challenge.challengedDeck
            join fetch challenge.rulesVersion
            where challenge.id = :challengeId
            """)
    Optional<Challenge> findByIdForUpdateWithDetails(@Param("challengeId") Long challengeId);

    /**
     * Lists invitations addressed to a player in the requested lifecycle state.
     *
     * @param userId invited player identifier
     * @param status state to filter, normally {@link ChallengeStatus#PENDING}
     * @return newest invitations first
     */
    @Query("""
            select distinct challenge
            from Challenge challenge
            join fetch challenge.challengerUser
            join fetch challenge.challengedUser
            join fetch challenge.challengerDeck
            left join fetch challenge.challengedDeck
            join fetch challenge.rulesVersion
            where challenge.challengedUser.id = :userId
              and challenge.status = :status
            order by challenge.createdAt desc, challenge.id desc
            """)
    List<Challenge> findAllReceivedByUserIdAndStatus(
            @Param("userId") UUID userId,
            @Param("status") ChallengeStatus status
    );

    /**
     * Lists invitations sent by a player in the requested lifecycle state.
     *
     * @param userId challenger identifier
     * @param status state to filter, normally {@link ChallengeStatus#PENDING}
     * @return newest invitations first
     */
    @Query("""
            select distinct challenge
            from Challenge challenge
            join fetch challenge.challengerUser
            join fetch challenge.challengedUser
            join fetch challenge.challengerDeck
            left join fetch challenge.challengedDeck
            join fetch challenge.rulesVersion
            where challenge.challengerUser.id = :userId
              and challenge.status = :status
            order by challenge.createdAt desc, challenge.id desc
            """)
    List<Challenge> findAllSentByUserIdAndStatus(
            @Param("userId") UUID userId,
            @Param("status") ChallengeStatus status
    );

    /**
     * Checks whether a directed challenge exists in a specific state.
     * The service calls this method in both directions to prevent duplicate invitations.
     */
    boolean existsByChallengerUser_IdAndChallengedUser_IdAndStatus(
            UUID challengerUserId,
            UUID challengedUserId,
            ChallengeStatus status
    );
}
