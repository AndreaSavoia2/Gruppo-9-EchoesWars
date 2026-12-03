package it.echoeswar.management.user.service;

import it.echoeswar.management.common.utils.FormatterString;
import it.echoeswar.management.mail.EmailVerificationMailEvent;
import it.echoeswar.management.mail.MailToSend;
import it.echoeswar.management.user.entity.EmailVerificationToken;
import it.echoeswar.management.user.entity.User;
import it.echoeswar.management.user.enumerated.AccountStatus;
import it.echoeswar.management.user.repository.EmailVerificationTokenRepository;
import it.echoeswar.management.user.repository.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.util.UriComponentsBuilder;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * Manages the email verification lifecycle for newly registered accounts.
 *
 * <p>Each pending account has at most one outstanding token. Only its SHA-256 hash is stored;
 * the raw token appears only in the transient email link and is never persisted.
 * Token persistence and event publication take place in the same transaction, while the mail
 * listener dispatches the message after that transaction commits.</p>
 */
@Service
public class EmailVerificationService {

    private static final SecureRandom RANDOM = new SecureRandom();
    private static final Pattern TOKEN_FORMAT = Pattern.compile("[A-Za-z0-9_-]{43}");
    private static final Duration RESEND_COOLDOWN = Duration.ofMinutes(1);
    private static final String INVALID_LINK = "Verification link is invalid or expired.";

    private final EmailVerificationTokenRepository tokenRepository;
    private final UserRepository userRepository;
    private final MailToSend mailToSend;
    private final ApplicationEventPublisher eventPublisher;
    private final String verificationUrl;
    private final Duration tokenTtl;

    /**
     * Creates the service with the configured public confirmation URL and token lifetime.
     *
     * @param tokenRepository stores and consumes outstanding verification tokens
     * @param userRepository looks up and locks accounts during confirmation and resend
     * @param mailToSend builds the confirmation message
     * @param eventPublisher publishes mail for dispatch after commit
     * @param verificationUrl public URL of the confirmation endpoint, without a token parameter
     * @param tokenTtl lifetime of a newly issued token
     * @throws IllegalArgumentException if the URL is blank or the lifetime is not positive
     */
    public EmailVerificationService(
            EmailVerificationTokenRepository tokenRepository,
            UserRepository userRepository,
            MailToSend mailToSend,
            ApplicationEventPublisher eventPublisher,
            @Value("${app.mail.verification-url}") String verificationUrl,
            @Value("${app.mail.verification-token-ttl}") Duration tokenTtl
    ) {
        if (verificationUrl == null || verificationUrl.isBlank()) {
            throw new IllegalArgumentException("Email verification URL must be configured.");
        }
        if (tokenTtl == null || tokenTtl.isZero() || tokenTtl.isNegative()) {
            throw new IllegalArgumentException("Email verification token TTL must be positive.");
        }
        this.tokenRepository = tokenRepository;
        this.userRepository = userRepository;
        this.mailToSend = mailToSend;
        this.eventPublisher = eventPublisher;
        this.verificationUrl = verificationUrl;
        this.tokenTtl = tokenTtl;
    }

    /**
     * Creates the first verification token for a newly registered pending account.
     *
     * <p>This method participates in the registration transaction. If registration rolls back,
     * neither the token nor its mail event is delivered.</p>
     *
     * @param user persisted account awaiting email verification
     * @throws IllegalArgumentException if the user has no ID, is deleted, or is not pending
     */
    @Transactional
    public void issueVerification(User user) {
        if (user.getId() == null
                || user.getAccountStatus() != AccountStatus.PENDING_EMAIL_VERIFICATION
                || user.getDeletedAt() != null) {
            throw new IllegalArgumentException("Only pending accounts can receive a verification link.");
        }
        createOrReplaceToken(user, new EmailVerificationToken(), Instant.now());
    }

    /**
     * Consumes a valid token and activates its account in one transaction.
     *
     * <p>The account row is locked before the conditional token deletion. This serializes
     * confirmation with resend and ensures that an expired, replaced, or previously consumed
     * token cannot activate an account.</p>
     *
     * @param rawToken token received from the confirmation link
     * @throws IllegalArgumentException if the token is malformed, missing, expired, already
     *         consumed, or belongs to an account that can no longer be activated
     */
    @Transactional
    public void confirm(String rawToken) {
        if (rawToken == null || !TOKEN_FORMAT.matcher(rawToken).matches()) {
            throw invalidLink();
        }

        String tokenHash = hash(rawToken);
        UUID userId = tokenRepository.findByTokenHash(tokenHash)
                .map(EmailVerificationToken::getUserId)
                .orElseThrow(this::invalidLink);

        // Use the same lock order as resend: user first, then the conditional token operation.
        User user = userRepository.findByIdForUpdate(userId).orElseThrow(this::invalidLink);
        if (user.getAccountStatus() != AccountStatus.PENDING_EMAIL_VERIFICATION
                || user.getDeletedAt() != null) {
            throw invalidLink();
        }

        Instant now = Instant.now();
        if (tokenRepository.consumeIfValid(userId, tokenHash, now) != 1) {
            throw invalidLink();
        }

        user.setEmailVerifiedAt(now);
        user.setAccountStatus(AccountStatus.ACTIVE);
    }

    /**
     * Replaces the outstanding token and requests another email for a pending account.
     *
     * <p>Unknown, active, and deleted accounts are silently ignored. A request made within
     * one minute of the previous issuance is also ignored. Callers can therefore return the
     * same response regardless of whether an email was sent.</p>
     *
     * @param email address to normalize and look up
     */
    @Transactional
    public void resend(String email) {
        String normalizedEmail = FormatterString.normalizeEmail(email);
        userRepository.findByEmailIgnoreCaseForUpdate(normalizedEmail)
                .filter(user -> user.getAccountStatus() == AccountStatus.PENDING_EMAIL_VERIFICATION)
                .filter(user -> user.getDeletedAt() == null)
                .ifPresent(user -> {
                    Instant now = Instant.now();
                    EmailVerificationToken token = tokenRepository.findByUserIdForUpdate(user.getId())
                            .orElseGet(EmailVerificationToken::new);
                    if (token.getIssuedAt() != null
                            && token.getIssuedAt().isAfter(now.minus(RESEND_COOLDOWN))) {
                        return;
                    }
                    createOrReplaceToken(user, token, now);
                });
    }

    /**
     * Stores a new token hash and publishes the message containing its raw value.
     *
     * @param user recipient account
     * @param token new token entity or the account's existing token entity
     * @param now issuance time used to calculate expiration
     */
    private void createOrReplaceToken(User user, EmailVerificationToken token, Instant now) {
        byte[] randomBytes = new byte[32];
        RANDOM.nextBytes(randomBytes);
        String rawToken = Base64.getUrlEncoder().withoutPadding().encodeToString(randomBytes);

        token.setUserId(user.getId());
        token.setTokenHash(hash(rawToken));
        token.setIssuedAt(now);
        token.setExpiresAt(now.plus(tokenTtl));
        tokenRepository.saveAndFlush(token);

        String link = UriComponentsBuilder.fromUriString(verificationUrl)
                .queryParam("token", rawToken)
                .build()
                .toUriString();
        eventPublisher.publishEvent(new EmailVerificationMailEvent(
                mailToSend.writeConfirmEmail(user, link)
        ));
    }

    /**
     * Returns the lowercase hexadecimal SHA-256 digest used for token lookups.
     *
     * @param rawToken URL-safe token sent to the user
     * @return fixed-length hash stored in the database
     */
    private String hash(String rawToken) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(rawToken.getBytes(StandardCharsets.US_ASCII));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is unavailable.", exception);
        }
    }

    /** Returns the same public error for every unusable confirmation link. */
    private IllegalArgumentException invalidLink() {
        return new IllegalArgumentException(INVALID_LINK);
    }
}
