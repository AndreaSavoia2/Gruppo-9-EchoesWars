package it.echoeswar.management.game.repository;

import it.echoeswar.management.game.entity.GameRuleVersion;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

/**
 * Loads the versioned rules used to build immutable match snapshots.
 */
public interface GameRuleVersionRepository extends JpaRepository<GameRuleVersion, Long> {

    /**
     * Finds the newest active rule version so new matches use the current game contract.
     *
     * @return the active rule version with the greatest database identifier, when one exists
     */
    Optional<GameRuleVersion> findFirstByActiveTrueOrderByIdDesc();
}
