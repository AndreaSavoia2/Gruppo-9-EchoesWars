package it.echoeswar.management.game.repository;

import it.echoeswar.management.game.entity.Challenge;
import org.springframework.data.jpa.repository.JpaRepository;

/** Persistent access to challenges created by automatic matchmaking. */
public interface MatchmakingChallengeRepository extends JpaRepository<Challenge, Long> {
}
