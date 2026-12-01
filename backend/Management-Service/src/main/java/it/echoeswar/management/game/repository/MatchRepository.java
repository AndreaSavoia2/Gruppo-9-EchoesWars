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
import java.util.List;
import java.util.UUID;

/**
 * Persistent access to matches, execution results, and participant history.
 *
 * <p>Participant filtering is intentionally implemented in the repository queries, not only in
 * controller code. Services still perform an explicit authorization check so a match can never be
 * returned to a user who is not one of its participants.</p>
 */
public interface MatchRepository extends JpaRepository<Match, Long> {

    /**
     * Returns the match created from a challenge, when the challenge has been accepted.
     *
     * @param challengeId challenge identifier
     * @return the associated match, when it has been created
     */
    Optional<Match> findByChallenge_Id(Long challengeId);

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
     * Loads the data required by the HTTP response without leaving lazy associations for the
     * controller. This is required because the match detail endpoint runs with
     * {@code open-in-view=false}.
     */
    @Query("""
            select gameMatch
            from Match gameMatch
            join fetch gameMatch.challenge challenge
            join fetch challenge.challengerUser
            join fetch challenge.challengedUser
            join fetch challenge.challengerDeck
            left join fetch challenge.challengedDeck
            left join fetch gameMatch.winnerUser
            where gameMatch.id = :matchId
            """)
    Optional<Match> findByIdWithDetails(@Param("matchId") Long matchId);

    /**
     * Checks whether a player already has a match whose execution has not yet finished.
     * Pending and running matches are both considered active by the services.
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

    /**
     * Loads completed matches owned by a participant in chronological order.
     * The participant predicate protects history consumers and the ascending order is useful for
     * cumulative mission progress; the HTTP service can reverse the result for newest-first views.
     */
    @Query("""
            select distinct gameMatch
            from Match gameMatch
            join fetch gameMatch.challenge challenge
            join fetch challenge.challengerUser challenger
            join fetch challenge.challengedUser challenged
            join fetch challenge.challengerDeck challengerDeck
            left join fetch challenge.challengedDeck challengedDeck
            left join fetch gameMatch.winnerUser winner
            where gameMatch.status = :status
              and (challenger.id = :userId or challenged.id = :userId)
            order by gameMatch.endedAt asc, gameMatch.id asc
            """)
    List<Match> findAllCompletedByParticipantId(
            @Param("userId") UUID userId,
            @Param("status") MatchStatus status
    );
}
