package it.echoeswar.management.game.entity;

import it.echoeswar.management.common.persistence.AuditableEntity;
import it.echoeswar.management.deck.entity.Deck;
import it.echoeswar.management.game.enumerated.MatchmakingRequestStatus;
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
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * Represents a persisted opponent search through automatic matchmaking.
 *
 * <p>The user, deck, MMR, and expiration date form the search snapshot when it
 * enters the queue and cannot be changed. The scheduler moves the request from
 * {@link MatchmakingRequestStatus#SEARCHING} to {@link MatchmakingRequestStatus#MATCHED},
 * {@link MatchmakingRequestStatus#EXPIRED}, or {@link MatchmakingRequestStatus#CANCELLED}.</p>
 */
@Entity
@Table(name = "matchmaking_requests")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MatchmakingRequest extends AuditableEntity {

    /** Database identifier of the queued search. */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false, updatable = false)
    private Long id;

    /** Player waiting for an opponent. */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false, updatable = false)
    private User user;

    /** Ready deck selected when the player entered the queue. */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "deck_id", nullable = false, updatable = false)
    private Deck deck;

    /** Player MMR copied at enqueue time so queue behavior is stable during the search. */
    @Column(name = "mmr_at_enqueue", nullable = false, updatable = false)
    private int mmrAtEnqueue;

    /** Current queue lifecycle state. */
    @Builder.Default
    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private MatchmakingRequestStatus status = MatchmakingRequestStatus.SEARCHING;

    /** Match created when this request is successfully paired. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "match_id")
    private Match match;

    /** Deadline after which the scheduler expires the request. */
    @Column(name = "expires_at", nullable = false, updatable = false)
    private LocalDateTime expiresAt;
}
