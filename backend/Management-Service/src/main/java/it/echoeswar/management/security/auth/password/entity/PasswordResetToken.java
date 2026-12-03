package it.echoeswar.management.security.auth.password.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

/**
 * Stores the current password-reset challenge for an account.
 *
 * <p>The user ID is the primary key, allowing only one outstanding reset link per account.
 * Only the SHA-256 hash is persisted; the raw token is included in the emailed link.</p>
 */
@Entity
@Table(name = "password_reset_tokens")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PasswordResetToken {

    /** Identifier of the account whose password may be changed. */
    @Id
    @Column(name = "user_id", nullable = false, updatable = false)
    private UUID userId;

    /** Lowercase hexadecimal SHA-256 hash of the token sent by email. */
    @Column(name = "token_hash", nullable = false, unique = true, length = 64)
    private String tokenHash;

    /** Issuance time used to enforce the resend cooldown. */
    @Column(name = "issued_at", nullable = false)
    private Instant issuedAt;

    /** Time after which the reset link is no longer valid. */
    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;
}
