package it.echoeswar.management.user.entity;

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
 * Stores the current email verification challenge for a pending account.
 *
 * <p>Each account has at most one outstanding challenge because {@code userId} is the primary
 * key. Only the SHA-256 hash is persisted; the raw token exists only in the email link.</p>
 */
@Entity
@Table(name = "email_verification_tokens")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class EmailVerificationToken {

    /** Identifier of the account to activate and primary key of this challenge. */
    @Id
    @Column(name = "user_id", nullable = false, updatable = false)
    private UUID userId;

    /** Lowercase hexadecimal SHA-256 hash of the opaque token sent by email. */
    @Column(name = "token_hash", nullable = false, unique = true, length = 64)
    private String tokenHash;

    /** Time at which this token was generated, used to enforce the resend cooldown. */
    @Column(name = "issued_at", nullable = false)
    private Instant issuedAt;

    /** Time after which the token can no longer activate the account. */
    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;
}
