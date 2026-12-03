package it.echoeswar.management.security.auth.password.service;

import it.echoeswar.management.common.utils.FormatterString;
import it.echoeswar.management.mail.MailToSend;
import it.echoeswar.management.mail.PasswordResetMailEvent;
import it.echoeswar.management.security.auth.password.PasswordPolicy;
import it.echoeswar.management.security.auth.password.entity.PasswordResetToken;
import it.echoeswar.management.security.auth.password.repository.PasswordResetTokenRepository;
import it.echoeswar.management.security.session.enumerated.SessionRevocationReason;
import it.echoeswar.management.security.session.service.AuthenticationSessionService;
import it.echoeswar.management.user.entity.User;
import it.echoeswar.management.user.repository.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.crypto.password.PasswordEncoder;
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
 * Issues password reset links and replaces credentials after a valid token is presented.
 *
 * <p>Only active, non-deleted accounts receive reset links. A request never reveals whether
 * its email address belongs to such an account. Each account has at most one outstanding
 * token, and only its SHA-256 hash is persisted.</p>
 */
@Service
public class PasswordResetService {

    private static final SecureRandom RANDOM = new SecureRandom();
    private static final Pattern TOKEN_FORMAT = Pattern.compile("[A-Za-z0-9_-]{43}");
    private static final Duration REQUEST_COOLDOWN = Duration.ofMinutes(1);
    private static final String INVALID_LINK = "Password reset link is invalid or expired.";

    private final PasswordResetTokenRepository tokenRepository;
    private final UserRepository userRepository;
    private final PasswordPolicy passwordPolicy;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationSessionService authenticationSessionService;
    private final MailToSend mailToSend;
    private final ApplicationEventPublisher eventPublisher;
    private final String resetUrl;
    private final Duration tokenTtl;

    /**
     * Creates the service using the public frontend form URL and token lifetime.
     *
     * @param tokenRepository stores password reset tokens
     * @param userRepository looks up and locks accounts
     * @param passwordPolicy validates replacement passwords
     * @param passwordEncoder hashes and compares passwords
     * @param authenticationSessionService revokes sessions after a successful reset
     * @param mailToSend prepares the reset email
     * @param eventPublisher schedules mail dispatch after commit
     * @param resetUrl public frontend reset form URL, without a token parameter
     * @param tokenTtl lifetime of a newly issued token
     */
    public PasswordResetService(
            PasswordResetTokenRepository tokenRepository,
            UserRepository userRepository,
            PasswordPolicy passwordPolicy,
            PasswordEncoder passwordEncoder,
            AuthenticationSessionService authenticationSessionService,
            MailToSend mailToSend,
            ApplicationEventPublisher eventPublisher,
            @Value("${app.mail.password-reset-url}") String resetUrl,
            @Value("${app.mail.password-reset-token-ttl}") Duration tokenTtl
    ) {
        if (resetUrl == null || resetUrl.isBlank()) {
            throw new IllegalArgumentException("Password reset URL must be configured.");
        }
        if (tokenTtl == null || tokenTtl.isZero() || tokenTtl.isNegative()) {
            throw new IllegalArgumentException("Password reset token TTL must be positive.");
        }
        this.tokenRepository = tokenRepository;
        this.userRepository = userRepository;
        this.passwordPolicy = passwordPolicy;
        this.passwordEncoder = passwordEncoder;
        this.authenticationSessionService = authenticationSessionService;
        this.mailToSend = mailToSend;
        this.eventPublisher = eventPublisher;
        this.resetUrl = resetUrl;
        this.tokenTtl = tokenTtl;
    }

    /**
     * Requests a reset link without revealing account existence or status.
     *
     * <p>A new link replaces the previous one only after the one-minute cooldown. Mail is
     * dispatched after the token transaction commits.</p>
     *
     * @param email address to normalize and look up
     */
    @Transactional
    public void requestReset(String email) {
        String normalizedEmail = FormatterString.normalizeEmail(email);
        userRepository.findByEmailIgnoreCaseForUpdate(normalizedEmail)
                .filter(user -> user.canAuthenticate(false))
                .ifPresent(user -> {
                    Instant now = Instant.now();
                    PasswordResetToken token = tokenRepository.findByUserIdForUpdate(user.getId())
                            .orElseGet(PasswordResetToken::new);
                    if (token.getIssuedAt() != null
                            && token.getIssuedAt().isAfter(now.minus(REQUEST_COOLDOWN))) {
                        return;
                    }
                    issueToken(user, token, now);
                });
    }

    /**
     * Atomically consumes an unexpired token, changes the password, and revokes all sessions.
     *
     * <p>No new session is created. After this method commits, the user must sign in with the
     * replacement password. Invalid, expired, and previously consumed links share one error.
     * If password validation fails, transaction rollback preserves the link for another try.</p>
     *
     * @param rawToken token supplied by the frontend reset form
     * @param newPassword replacement plaintext password
     * @throws IllegalArgumentException if the link is unusable or the new password fails policy
     */
    @Transactional
    public void confirmReset(String rawToken, String newPassword) {
        if (rawToken == null || !TOKEN_FORMAT.matcher(rawToken).matches()) {
            throw invalidLink();
        }
        String tokenHash = hash(rawToken);
        UUID userId = tokenRepository.findByTokenHash(tokenHash)
                .map(PasswordResetToken::getUserId)
                .orElseThrow(this::invalidLink);

        // Request and confirmation lock the user first, then operate on the token.
        User user = userRepository.findByIdForUpdate(userId).orElseThrow(this::invalidLink);
        if (!user.canAuthenticate(false)) {
            throw invalidLink();
        }
        Instant now = Instant.now();
        if (tokenRepository.consumeIfValid(userId, tokenHash, now) != 1) {
            throw invalidLink();
        }
        // A later failure rolls this deletion back, allowing correction of an invalid password.
        passwordPolicy.validateForRegistration(newPassword);
        if (passwordEncoder.matches(newPassword, user.getPassword())) {
            throw new IllegalArgumentException("New password must differ from the current password.");
        }

        user.setPassword(passwordEncoder.encode(newPassword));
        user.setPasswordChangedAt(now);
        authenticationSessionService.revokeAllSessions(userId, SessionRevocationReason.PASSWORD_RESET);
    }

    private void issueToken(User user, PasswordResetToken token, Instant now) {
        byte[] randomBytes = new byte[32];
        RANDOM.nextBytes(randomBytes);
        String rawToken = Base64.getUrlEncoder().withoutPadding().encodeToString(randomBytes);

        token.setUserId(user.getId());
        token.setTokenHash(hash(rawToken));
        token.setIssuedAt(now);
        token.setExpiresAt(now.plus(tokenTtl));
        tokenRepository.saveAndFlush(token);

        String link = UriComponentsBuilder.fromUriString(resetUrl)
                .queryParam("token", rawToken)
                .build()
                .toUriString();
        eventPublisher.publishEvent(new PasswordResetMailEvent(
                mailToSend.writePasswordResetEmail(user, link)
        ));
    }

    private String hash(String rawToken) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(rawToken.getBytes(StandardCharsets.US_ASCII));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is unavailable.", exception);
        }
    }

    private IllegalArgumentException invalidLink() {
        return new IllegalArgumentException(INVALID_LINK);
    }
}
