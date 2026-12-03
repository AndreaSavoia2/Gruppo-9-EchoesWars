package it.echoeswar.management.security.auth.password.repository;

import it.echoeswar.management.security.auth.password.entity.PasswordResetToken;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

/** Persistence operations for single-use password-reset challenges. */
public interface PasswordResetTokenRepository extends JpaRepository<PasswordResetToken, UUID> {

    /**
     * Finds the challenge associated with a presented token hash.
     *
     * @param tokenHash SHA-256 hash of the raw token
     * @return the matching challenge, if any
     */
    Optional<PasswordResetToken> findByTokenHash(String tokenHash);

    /**
     * Locks an account's current challenge while a replacement link is considered.
     *
     * @param userId account identifier
     * @return the existing challenge, if any
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select token from PasswordResetToken token where token.userId = :userId")
    Optional<PasswordResetToken> findByUserIdForUpdate(@Param("userId") UUID userId);

    /**
     * Consumes a matching token only when it has not expired.
     *
     * @param userId account identifier
     * @param tokenHash SHA-256 hash of the raw token
     * @param now current time used for the strict expiration check
     * @return {@code 1} if a valid token was consumed, otherwise {@code 0}
     */
    @Modifying
    @Query("""
            delete from PasswordResetToken token
            where token.userId = :userId
              and token.tokenHash = :tokenHash
              and token.expiresAt > :now
            """)
    int consumeIfValid(
            @Param("userId") UUID userId,
            @Param("tokenHash") String tokenHash,
            @Param("now") Instant now
    );

    /**
     * Invalidates any outstanding reset link after another password change.
     *
     * @param userId account identifier
     * @return number of deleted token rows
     */
    @Modifying
    @Query("delete from PasswordResetToken token where token.userId = :userId")
    int deleteByUserId(@Param("userId") UUID userId);
}
