package it.echoeswar.management.user.repository;

import it.echoeswar.management.user.entity.EmailVerificationToken;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

/** Persistence operations for the single outstanding email verification token per user. */
public interface EmailVerificationTokenRepository extends JpaRepository<EmailVerificationToken, UUID> {

    /**
     * Finds the challenge associated with a presented token hash.
     *
     * <p>The caller must still check account state and atomically consume the token.</p>
     *
     * @param tokenHash SHA-256 hash of the presented raw token
     * @return the matching challenge, if any
     */
    Optional<EmailVerificationToken> findByTokenHash(String tokenHash);

    /**
     * Locks the current challenge while a pending account is considered for resend.
     *
     * @param userId account identifier
     * @return the existing challenge, if any
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select token from EmailVerificationToken token where token.userId = :userId")
    Optional<EmailVerificationToken> findByUserIdForUpdate(@Param("userId") UUID userId);

    /**
     * Deletes a matching token only when it has not expired.
     *
     * <p>The affected row count makes confirmation single-use, including under concurrent
     * requests. The caller performs the account activation in the same transaction.</p>
     *
     * @param userId account identifier
     * @param tokenHash SHA-256 hash of the presented raw token
     * @param now current time used for the strict expiration check
     * @return {@code 1} if a valid token was consumed, otherwise {@code 0}
     */
    @Modifying
    @Query("""
            delete from EmailVerificationToken token
            where token.userId = :userId
              and token.tokenHash = :tokenHash
              and token.expiresAt > :now
            """)
    int consumeIfValid(
            @Param("userId") UUID userId,
            @Param("tokenHash") String tokenHash,
            @Param("now") Instant now
    );
}
