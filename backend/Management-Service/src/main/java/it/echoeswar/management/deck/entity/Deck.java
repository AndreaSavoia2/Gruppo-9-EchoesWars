package it.echoeswar.management.deck.entity;

import it.echoeswar.management.common.persistence.AuditableEntity;
import it.echoeswar.management.deck.enumerated.DeckStatus;
import it.echoeswar.management.deck.enumerated.DeckType;
import it.echoeswar.management.deck.enumerated.StarterDeckCode;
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
 * A deck built under a specific {@link DeckRule}.
 *
 * <p>Starter templates are represented by STARTER rows without an owner. Once selected, their
 * composition is cloned into an owned STARTER row. This keeps both templates and personal decks
 * in the same deck/deck-card model.</p>
 */
@Entity
@Table(name = "decks")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Deck extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false, updatable = false)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id")
    private User user;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "deck_rule_id", nullable = false)
    private DeckRule deckRule;

    @Column(name = "name", nullable = false, length = 100)
    private String name;

    @Builder.Default
    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private DeckStatus status = DeckStatus.READY;

    @Builder.Default
    @Enumerated(EnumType.STRING)
    @Column(name = "deck_type", nullable = false, length = 20)
    private DeckType deckType = DeckType.CUSTOM;

    @Enumerated(EnumType.STRING)
    @Column(name = "starter_code", length = 20)
    private StarterDeckCode starterCode;

    @Column(name = "deleted_at")
    private LocalDateTime deletedAt;
}
