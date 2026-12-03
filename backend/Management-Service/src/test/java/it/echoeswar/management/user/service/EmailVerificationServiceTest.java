package it.echoeswar.management.user.service;

import it.echoeswar.management.mail.EmailVerificationMailEvent;
import it.echoeswar.management.mail.Mail;
import it.echoeswar.management.mail.MailToSend;
import it.echoeswar.management.user.entity.EmailVerificationToken;
import it.echoeswar.management.user.entity.User;
import it.echoeswar.management.user.enumerated.AccountStatus;
import it.echoeswar.management.user.repository.EmailVerificationTokenRepository;
import it.echoeswar.management.user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class EmailVerificationServiceTest {

    private static final UUID USER_ID = UUID.fromString("00000000-0000-0000-0000-000000000022");
    private static final String EMAIL = "player@example.com";
    private static final String RAW_TOKEN = "A".repeat(43);

    @Mock
    private EmailVerificationTokenRepository tokenRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private MailToSend mailToSend;
    @Mock
    private ApplicationEventPublisher eventPublisher;

    private EmailVerificationService service;

    @BeforeEach
    void setUp() {
        service = new EmailVerificationService(
                tokenRepository,
                userRepository,
                mailToSend,
                eventPublisher,
                "https://example.com/confirm-email",
                Duration.ofHours(24)
        );
    }

    @Test
    void issuingVerificationStoresOnlyTokenHashAndPublishesConfirmationEmail() {
        User user = pendingUser();
        Mail mail = Mail.builder().mailTo(EMAIL).build();
        when(mailToSend.writeConfirmEmail(eq(user), anyString())).thenReturn(mail);

        service.issueVerification(user);

        ArgumentCaptor<EmailVerificationToken> tokenCaptor =
                ArgumentCaptor.forClass(EmailVerificationToken.class);
        verify(tokenRepository).saveAndFlush(tokenCaptor.capture());
        EmailVerificationToken token = tokenCaptor.getValue();
        assertEquals(USER_ID, token.getUserId());
        assertEquals(64, token.getTokenHash().length());
        assertNotNull(token.getIssuedAt());
        assertEquals(token.getIssuedAt().plus(Duration.ofHours(24)), token.getExpiresAt());

        ArgumentCaptor<String> linkCaptor = ArgumentCaptor.forClass(String.class);
        verify(mailToSend).writeConfirmEmail(eq(user), linkCaptor.capture());
        String link = linkCaptor.getValue();
        assertTrue(link.startsWith("https://example.com/confirm-email?token="));
        String rawToken = link.substring(link.indexOf("token=") + 6);
        assertEquals(43, rawToken.length());
        assertFalse(token.getTokenHash().equals(rawToken));
        verify(eventPublisher).publishEvent(new EmailVerificationMailEvent(mail));
    }

    @Test
    void validTokenIsConsumedAndActivatesTheAccount() {
        User user = pendingUser();
        EmailVerificationToken token = token();
        when(tokenRepository.findByTokenHash(anyString())).thenReturn(Optional.of(token));
        when(userRepository.findByIdForUpdate(USER_ID)).thenReturn(Optional.of(user));
        when(tokenRepository.consumeIfValid(eq(USER_ID), anyString(), any(Instant.class)))
                .thenReturn(1);

        service.confirm(RAW_TOKEN);

        ArgumentCaptor<Instant> nowCaptor = ArgumentCaptor.forClass(Instant.class);
        verify(tokenRepository).consumeIfValid(eq(USER_ID), anyString(), nowCaptor.capture());
        assertEquals(AccountStatus.ACTIVE, user.getAccountStatus());
        assertEquals(nowCaptor.getValue(), user.getEmailVerifiedAt());
    }

    @Test
    void malformedTokenIsRejectedWithoutDatabaseLookup() {
        assertThrows(IllegalArgumentException.class, () -> service.confirm("invalid"));

        verifyNoInteractions(tokenRepository, userRepository);
    }

    @Test
    void unknownTokenIsRejected() {
        when(tokenRepository.findByTokenHash(anyString())).thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class, () -> service.confirm(RAW_TOKEN));

        verifyNoInteractions(userRepository);
    }

    @Test
    void expiredTokenCannotActivateTheAccount() {
        User user = pendingUser();
        EmailVerificationToken token = token();
        token.setExpiresAt(Instant.now().minusSeconds(1));
        when(tokenRepository.findByTokenHash(anyString())).thenReturn(Optional.of(token));
        when(userRepository.findByIdForUpdate(USER_ID)).thenReturn(Optional.of(user));
        when(tokenRepository.consumeIfValid(eq(USER_ID), anyString(), any(Instant.class)))
                .thenReturn(0);

        assertThrows(IllegalArgumentException.class, () -> service.confirm(RAW_TOKEN));

        assertEquals(AccountStatus.PENDING_EMAIL_VERIFICATION, user.getAccountStatus());
        assertNull(user.getEmailVerifiedAt());
    }

    @Test
    void consumedTokenCannotBeUsedAgain() {
        User user = pendingUser();
        when(tokenRepository.findByTokenHash(anyString()))
                .thenReturn(Optional.of(token()), Optional.empty());
        when(userRepository.findByIdForUpdate(USER_ID)).thenReturn(Optional.of(user));
        when(tokenRepository.consumeIfValid(eq(USER_ID), anyString(), any(Instant.class)))
                .thenReturn(1);

        service.confirm(RAW_TOKEN);
        assertThrows(IllegalArgumentException.class, () -> service.confirm(RAW_TOKEN));

        assertEquals(AccountStatus.ACTIVE, user.getAccountStatus());
        verify(tokenRepository).consumeIfValid(eq(USER_ID), anyString(), any(Instant.class));
    }

    @Test
    void resendWithinCooldownDoesNotReplaceTokenOrPublishEmail() {
        User user = pendingUser();
        EmailVerificationToken token = token();
        token.setIssuedAt(Instant.now());
        when(userRepository.findByEmailIgnoreCaseForUpdate(EMAIL)).thenReturn(Optional.of(user));
        when(tokenRepository.findByUserIdForUpdate(USER_ID)).thenReturn(Optional.of(token));

        service.resend(EMAIL);

        verify(tokenRepository, never()).saveAndFlush(any(EmailVerificationToken.class));
        verifyNoInteractions(mailToSend, eventPublisher);
    }

    private User pendingUser() {
        return User.builder()
                .id(USER_ID)
                .email(EMAIL)
                .accountStatus(AccountStatus.PENDING_EMAIL_VERIFICATION)
                .build();
    }

    private EmailVerificationToken token() {
        return EmailVerificationToken.builder()
                .userId(USER_ID)
                .tokenHash("f".repeat(64))
                .issuedAt(Instant.now().minus(Duration.ofMinutes(2)))
                .expiresAt(Instant.now().plus(Duration.ofHours(1)))
                .build();
    }
}
