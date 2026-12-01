package it.echoeswar.management.game.entity;

import tools.jackson.databind.JsonNode;
import it.echoeswar.management.common.persistence.CreatedAtEntity;
import it.echoeswar.management.game.enumerated.MatchResult;
import it.echoeswar.management.game.enumerated.MatchStatus;
import it.echoeswar.management.user.entity.User;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDateTime;

/**
 * Persisted execution state, result, and replay of one challenge simulation.
 *
 * <p>The normal lifecycle is {@link MatchStatus#PENDING} → {@link MatchStatus#RUNNING} →
 * {@link MatchStatus#COMPLETED}. A missing snapshot or engine failure moves the match to
 * {@link MatchStatus#FAILED}. The first state transition is claimed in a short transaction,
 * the engine runs outside the transaction, and the result is persisted in a second transaction.
 * This keeps database locks short while preventing duplicate execution.</p>
 */
@Entity
@Table(name = "matches")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Match extends CreatedAtEntity {

    /** Database identifier returned by match history and detail endpoints. */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false, updatable = false)
    private Long id;

    /** Challenge containing the participants, decks, rules, and engine input snapshot. */
    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "challenge_id", nullable = false)
    private Challenge challenge;

    /** Lifecycle status of the simulation associated with the challenge. */
    @Builder.Default
    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private MatchStatus status = MatchStatus.PENDING;

    /** Engine outcome; it is populated only after a successful simulation. */
    @Enumerated(EnumType.STRING)
    @Column(name = "result", length = 30)
    private MatchResult result;

    /** Winner of the match, or null when the outcome is a draw or is not available yet. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "winner_user_id")
    private User winnerUser;

    /** Final life total of player one, as reported by the engine. */
    @Column(name = "player_one_final_life")
    private Integer playerOneFinalLife;

    /** Final life total of player two, as reported by the engine. */
    @Column(name = "player_two_final_life")
    private Integer playerTwoFinalLife;

    /** Number of rounds played by the engine. */
    @Column(name = "total_rounds")
    private Integer totalRounds;

    /** Public replay JSON returned by the engine for match detail views. */
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "replay")
    private JsonNode replay;

    /** Engine build identifier that produced the result. */
    @Column(name = "engine_version", length = 100)
    private String engineVersion;

    /** Diagnostic reason stored when execution fails. */
    @Column(name = "failure_reason", columnDefinition = "TEXT")
    private String failureReason;

    /** Time at which the asynchronous engine execution was claimed. */
    @Column(name = "started_at")
    private LocalDateTime startedAt;

    /** Time at which execution completed or failed. */
    @Column(name = "ended_at")
    private LocalDateTime endedAt;

    /**
     * Timestamp at which both players' ratings were updated for this match.
     * This value makes the operation idempotent, including in case of duplicate attempts.
     */
    @Column(name = "rating_applied_at")
    private LocalDateTime ratingAppliedAt;

    /**
     * Timestamp at which both players received their match credit rewards.
     * This value makes the reward operation idempotent, including in case of duplicate attempts.
     */
    @Column(name = "credit_rewards_applied_at")
    private LocalDateTime creditRewardsAppliedAt;
}
