package it.echoeswar.management.social.entity;

import it.echoeswar.management.catalog.entity.Card;
import it.echoeswar.management.social.enumerated.TradeStatus;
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

import java.time.Instant;

/**
 * Card-trade proposal between the participants of an accepted friendship.
 */
@Entity
@Table(name = "trades")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Trade {

    /** Primary key of the trade proposal. */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false, updatable = false)
    private Long id;

    /** UTC instant at which this proposal was created. Set by the application Clock. */
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    /** UTC instant of the most recent lifecycle transition. Set by the application Clock. */
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    /** Accepted friendship that authorizes this trade. */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "friendship_id", nullable = false)
    private Friendship friendship;

    /** User who initiated the trade. */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "proposer_user_id", nullable = false)
    private User senderUser;

    /** Other friendship participant who may accept or reject the trade. */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "recipient_user_id", nullable = false)
    private User recipientUser;

    /** Card offered by the sender. */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "proposer_card_id", nullable = false)
    private Card offeredCard;

    /**
     * Card requested from the recipient.
     *
     * <p>New proposals always set this association. It remains nullable in the mapping only so
     * expired rows from the pre-trading scaffold, which had no requested card, stay readable.
     * The migration prevents every actionable state from having a null requested card.</p>
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "recipient_card_id")
    private Card requestedCard;

    /** Current lifecycle state of the trade. */
    @Builder.Default
    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private TradeStatus status = TradeStatus.PENDING;

    /** Timestamp at which the trade completed successfully. */
    @Column(name = "completed_at")
    private Instant completedAt;

    /** UTC instant after which a pending trade can no longer be accepted. */
    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;
}
