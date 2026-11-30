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
 * Challenge generated for a match between two users and their selected decks.
 */
@Entity
@Table(name = "challenges")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Challenge extends CreatedAtEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false, updatable = false)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "challenger_user_id", nullable = false)
    private User challengerUser;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "challenged_user_id", nullable = false)
    private User challengedUser;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "challenger_deck_id", nullable = false)
    private Deck challengerDeck;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "challenged_deck_id")
    private Deck challengedDeck;

    /**
     * Immutable game-rule version selected when the two players are matched.
     */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "rules_version_id", nullable = false)
    private GameRuleVersion rulesVersion;

    /**
     * Complete immutable simulation input generated after the identifier is assigned.
     */
    @Getter(AccessLevel.NONE)
    @Setter(AccessLevel.NONE)
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "input_snapshot")
    private JsonNode inputSnapshot;

    @Builder.Default
    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private ChallengeStatus status = ChallengeStatus.PENDING;

    @Column(name = "accepted_at")
    private LocalDateTime acceptedAt;

    @Column(name = "rejected_at")
    private LocalDateTime rejectedAt;

    @Column(name = "cancelled_at")
    private LocalDateTime cancelledAt;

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
