package it.echoeswar.management.game.entity;

import it.echoeswar.management.common.persistence.CreatedAtEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Versioned game-rule configuration captured by a challenge snapshot.
 *
 * <p>Only active versions can be selected for new matches. Once a challenge has stored its
 * snapshot, this entity describes the rules that the engine must use even if a newer version is
 * activated later.</p>
 */
@Entity
@Table(name = "game_rule_versions")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class GameRuleVersion extends CreatedAtEntity {

    /** Database identifier referenced by a challenge snapshot. */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false, updatable = false)
    private Long id;

    /** Stable rule-set code used to identify the game mode. */
    @Column(name = "code", nullable = false, length = 50)
    private String code;

    /** Monotonic version number of the rule set. */
    @Column(name = "version", nullable = false)
    private int version;

    /** Starting life total assigned to each player. */
    @Builder.Default
    @Column(name = "initial_life", nullable = false)
    private int initialLife = 10;

    /** Maximum number of rounds the engine may simulate. */
    @Builder.Default
    @Column(name = "max_rounds", nullable = false)
    private int maxRounds = 100;

    /** Whether this version can be selected for newly created matches. */
    @Builder.Default
    @Column(name = "is_active", nullable = false)
    private boolean active = true;
}
