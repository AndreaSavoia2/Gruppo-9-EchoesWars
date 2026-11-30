package it.echoeswar.management.game.repository;

import it.echoeswar.management.game.entity.PlayerRating;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

/**
 * Access to MMR ratings reserved for matchmaking services.
 */
public interface PlayerRatingRepository extends JpaRepository<PlayerRating, UUID> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            select rating
            from PlayerRating rating
            where rating.userId = :userId
            """)
    Optional<PlayerRating> findByUserIdForUpdate(@Param("userId") UUID userId);
}
