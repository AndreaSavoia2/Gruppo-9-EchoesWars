package it.echoeswar.management.game.repository;

import it.echoeswar.management.game.entity.Match;
import it.echoeswar.management.game.enumerated.MatchStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.Collection;
import java.util.UUID;

/** Persistent access to matches and their simulation results. */
public interface MatchRepository extends JpaRepository<Match, Long> {

    /**
     * Loads and locks the match together with its challenge during short state transitions.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            select gameMatch
            from Match gameMatch
            join fetch gameMatch.challenge challenge
            where gameMatch.id = :matchId
            """)
    Optional<Match> findByIdForUpdateWithChallenge(@Param("matchId") Long matchId);

    /**
     * Loads the data required by the HTTP response without leaving lazy associations for the controller.
     */
    @Query("""
            select gameMatch
            from Match gameMatch
            join fetch gameMatch.challenge challenge
            join fetch challenge.challengerUser
            join fetch challenge.challengedUser
            left join fetch gameMatch.winnerUser
            where gameMatch.id = :matchId
            """)
    Optional<Match> findByIdWithDetails(@Param("matchId") Long matchId);

    /**
     * Checks whether a player already has a match whose execution has not yet finished.
     */
    @Query("""
            select case when count(gameMatch) > 0 then true else false end
            from Match gameMatch
            join gameMatch.challenge challenge
            where (challenge.challengerUser.id = :userId or challenge.challengedUser.id = :userId)
              and gameMatch.status in :statuses
            """)
    boolean existsActiveMatchForUser(
            @Param("userId") UUID userId,
            @Param("statuses") Collection<MatchStatus> statuses
    );

    /**
     * Counts completed simulations involving a player.
     *
     * <p>The game model has no separate validity marker, so a successfully completed match
     * is the available, explicit definition of a valid match for trading eligibility.</p>
     */
    @Query("""
            select count(gameMatch)
            from Match gameMatch
            join gameMatch.challenge challenge
            where (challenge.challengerUser.id = :userId
                   or challenge.challengedUser.id = :userId)
              and gameMatch.status = :status
            """)
    long countMatchesByParticipantIdAndStatus(
            @Param("userId") UUID userId,
            @Param("status") MatchStatus status
    );

    /** Returns the number of successfully completed matches for trading eligibility. */
    default long countCompletedMatchesByParticipantId(UUID userId) {
        return countMatchesByParticipantIdAndStatus(userId, MatchStatus.COMPLETED);
    }
}
