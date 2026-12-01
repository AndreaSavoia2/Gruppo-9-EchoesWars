package it.echoeswar.management.game.entity;

import it.echoeswar.management.common.persistence.AuditableEntity;
import it.echoeswar.management.user.entity.User;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.MapsId;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.UUID;

/**
 * Represents the internal MMR rating uniquely associated with a player.
 *
 * <p>This value must not be exposed through DTOs or public APIs. Matchmaking reads it when a
 * request is enqueued, while match completion locks both rows before applying the Elo update so
 * concurrent matches cannot overwrite one another's ratings.</p>
 */
@Entity
@Table(name = "player_ratings")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PlayerRating extends AuditableEntity {

    /** Shared primary key derived from {@link #user}; leave it unset on a new rating. */
    @Id
    @Column(name = "user_id", nullable = false, updatable = false)
    private UUID userId;

    /** Player owning the internal rating row. */
    @MapsId
    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false, updatable = false)
    private User user;

    /** Current matchmaking rating, initialized from the configured default. */
    @Builder.Default
    @Column(name = "mmr", nullable = false)
    private int mmr = 1000;
}
