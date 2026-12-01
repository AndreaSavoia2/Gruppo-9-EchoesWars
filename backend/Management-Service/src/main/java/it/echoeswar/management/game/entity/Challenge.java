package it.echoeswar.management.game.entity;

import tools.jackson.databind.JsonNode;
import it.echoeswar.management.common.persistence.CreatedAtEntity;
import it.echoeswar.management.deck.entity.Deck;
import it.echoeswar.management.game.enumerated.ChallengeStatus;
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
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDateTime;

/**
 * Coordinates the players, decks, rules, and immutable input snapshot of one match.
 *
 * <p>A direct friend challenge starts as {@link ChallengeStatus#PENDING}: the challenger
 * selects a ready deck and the invited player later selects the second deck. Acceptance stores
 * both choices, creates the snapshot, and lets the service create the corresponding
 * {@code Match}. Automatic matchmaking creates the same entity already in the
 * {@link ChallengeStatus#ACCEPTED} state, so both entry points share the execution pipeline.</p>
 */
@Entity
@Table(name = "challenges")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Challenge extends CreatedAtEntity {

    /** Database identifier used to correlate the challenge and its match. */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false, updatable = false)
    private Long id;

    /** Player who initiated the challenge or was selected as player one by matchmaking. */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "challenger_user_id", nullable = false)
    private User challengerUser;

    /** Invited opponent or player two selected by automatic matchmaking. */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "challenged_user_id", nullable = false)
    private User challengedUser;

    /** Ready deck locked in by the challenger when the challenge is created. */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "challenger_deck_id", nullable = false)
    private Deck challengerDeck;

    /** Ready deck selected by the invited player; it is null while a challenge is pending. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "challenged_deck_id")
    private Deck challengedDeck;

    /**
     * Immutable game-rule version selected when the two players are matched.
     * The version is copied into the input snapshot so later catalog changes cannot alter a match.
     */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "rules_version_id", nullable = false)
    private GameRuleVersion rulesVersion;

    /**
     * Complete immutable simulation input generated after the identifier is assigned.
     * It contains rules, card definitions, players, decks, and the random seed consumed by the
     * engine. The JSON is initialized once and is then used as the reproducible source of truth.
     */
    @Getter(AccessLevel.NONE)
    @Setter(AccessLevel.NONE)
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "input_snapshot")
    private JsonNode inputSnapshot;

    /** Lifecycle state of the invitation before and after the invited player responds. */
    @Builder.Default
    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private ChallengeStatus status = ChallengeStatus.PENDING;

    /** Time at which the invited player accepted the challenge. */
    @Column(name = "accepted_at")
    private LocalDateTime acceptedAt;

    /** Time at which the invited player rejected the challenge. */
    @Column(name = "rejected_at")
    private LocalDateTime rejectedAt;

    /** Time at which the challenger cancelled the challenge. */
    @Column(name = "cancelled_at")
    private LocalDateTime cancelledAt;

    /** Optional expiration time reserved for challenge lifecycle policies. */
    @Column(name = "expires_at")
    private LocalDateTime expiresAt;

    /**
     * Returns a snapshot copy to prevent accidental modifications to the persisted JSON.
     */
    public JsonNode getInputSnapshot() {
        return inputSnapshot == null ? null : inputSnapshot.deepCopy();
    }

    /**
     * Initializes the snapshot exactly once after the challenge identifier is assigned.
     */
    public void initializeInputSnapshot(JsonNode inputSnapshot) {
        if (inputSnapshot == null) {
            throw new IllegalArgumentException("The input snapshot cannot be null.");
        }
        if (this.inputSnapshot != null) {
            throw new IllegalStateException("The challenge input snapshot is immutable.");
        }
        this.inputSnapshot = inputSnapshot.deepCopy();
    }
}
