package it.echoeswar.management.security.auth.password.service;

import it.echoeswar.management.mail.Mail;
import it.echoeswar.management.mail.MailToSend;
import it.echoeswar.management.mail.PasswordResetMailEvent;
import it.echoeswar.management.security.auth.password.PasswordPolicy;
import it.echoeswar.management.security.auth.password.entity.PasswordResetToken;
import it.echoeswar.management.security.auth.password.repository.PasswordResetTokenRepository;
import it.echoeswar.management.security.session.enumerated.SessionRevocationReason;
import it.echoeswar.management.security.session.service.AuthenticationSessionService;
import it.echoeswar.management.user.entity.User;
import it.echoeswar.management.user.enumerated.AccountStatus;
import it.echoeswar.management.user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.crypto.password.PasswordEncoder;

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
class PasswordResetServiceTest {

    private static final UUID USER_ID = UUID.fromString("00000000-0000-0000-0000-000000000033");
    private static final String EMAIL = "player@example.com";
    private static final String NEW_PASSWORD = "a-new-secure-password";
    private static final String RAW_TOKEN = "A".repeat(43);

    @Mock private PasswordResetTokenRepository tokenRepository;
    @Mock private UserRepository userRepository;
    @Mock private PasswordPolicy passwordPolicy;
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private AuthenticationSessionService authenticationSessionService;
    @Mock private MailToSend mailToSend;
    @Mock private ApplicationEventPublisher eventPublisher;

    private PasswordResetService service;

    @BeforeEach
    void setUp() {
        service = new PasswordResetService(
                tokenRepository,
                userRepository,
                passwordPolicy,
                passwordEncoder,
                authenticationSessionService,
                mailToSend,
                eventPublisher,
                "http://localhost:5173/reset-password",
                Duration.ofMinutes(30)
        );
    }

    @Test
    void unknownEmailDoesNotIssueTokenOrDiscloseAccount() {
        when(userRepository.findByEmailIgnoreCaseForUpdate(EMAIL)).thenReturn(Optional.empty());

        service.requestReset(EMAIL);

        verifyNoInteractions(tokenRepository, mailToSend, eventPublisher);
    }

    @Test
    void pendingAccountDoesNotReceivePasswordResetEmail() {
        User user = activeUser();
        user.setAccountStatus(AccountStatus.PENDING_EMAIL_VERIFICATION);
        when(userRepository.findByEmailIgnoreCaseForUpdate(EMAIL)).thenReturn(Optional.of(user));

        service.requestReset(EMAIL);

        verifyNoInteractions(tokenRepository, mailToSend, eventPublisher);
    }

    @Test
    void disabledAccountDoesNotReceivePasswordResetEmail() {
        User user = activeUser();
        user.setAccountStatus(AccountStatus.DISABLED);
        when(userRepository.findByEmailIgnoreCaseForUpdate(EMAIL)).thenReturn(Optional.of(user));

        service.requestReset(EMAIL);

        verifyNoInteractions(tokenRepository, mailToSend, eventPublisher);
    }

    @Test
    void deletedAccountDoesNotReceivePasswordResetEmail() {
        User user = activeUser();
        user.setDeletedAt(Instant.now());
        when(userRepository.findByEmailIgnoreCaseForUpdate(EMAIL)).thenReturn(Optional.of(user));

        service.requestReset(EMAIL);

        verifyNoInteractions(tokenRepository, mailToSend, eventPublisher);
    }

    @Test
    void activeAccountGetsHashedTokenAndFrontendLink() {
        User user = activeUser();
        Mail mail = Mail.builder().mailTo(EMAIL).build();
        when(userRepository.findByEmailIgnoreCaseForUpdate(EMAIL)).thenReturn(Optional.of(user));
        when(tokenRepository.findByUserIdForUpdate(USER_ID)).thenReturn(Optional.empty());
        when(mailToSend.writePasswordResetEmail(eq(user), anyString())).thenReturn(mail);

        service.requestReset(EMAIL);

        ArgumentCaptor<PasswordResetToken> tokenCaptor =
                ArgumentCaptor.forClass(PasswordResetToken.class);
        verify(tokenRepository).saveAndFlush(tokenCaptor.capture());
        PasswordResetToken token = tokenCaptor.getValue();
        assertEquals(USER_ID, token.getUserId());
        assertEquals(64, token.getTokenHash().length());
        assertNotNull(token.getIssuedAt());
        assertEquals(token.getIssuedAt().plus(Duration.ofMinutes(30)), token.getExpiresAt());

        ArgumentCaptor<String> linkCaptor = ArgumentCaptor.forClass(String.class);
        verify(mailToSend).writePasswordResetEmail(eq(user), linkCaptor.capture());
        String link = linkCaptor.getValue();
        assertTrue(link.startsWith("http://localhost:5173/reset-password?token="));
        assertEquals(43, link.substring(link.indexOf("token=") + 6).length());
        assertFalse(link.contains(token.getTokenHash()));
        verify(eventPublisher).publishEvent(new PasswordResetMailEvent(mail));
    }

    @Test
    void requestWithinCooldownDoesNotReplaceTokenOrSendEmail() {
        User user = activeUser();
        PasswordResetToken token = token();
        token.setIssuedAt(Instant.now());
        when(userRepository.findByEmailIgnoreCaseForUpdate(EMAIL)).thenReturn(Optional.of(user));
        when(tokenRepository.findByUserIdForUpdate(USER_ID)).thenReturn(Optional.of(token));

        service.requestReset(EMAIL);

        verify(tokenRepository, never()).saveAndFlush(any(PasswordResetToken.class));
        verifyNoInteractions(mailToSend, eventPublisher);
    }

    @Test
    void validTokenChangesPasswordAndRevokesAllSessions() {
        User user = activeUser();
        when(tokenRepository.findByTokenHash(anyString())).thenReturn(Optional.of(token()));
        when(userRepository.findByIdForUpdate(USER_ID)).thenReturn(Optional.of(user));
        when(tokenRepository.consumeIfValid(eq(USER_ID), anyString(), any(Instant.class)))
                .thenReturn(1);
        when(passwordEncoder.encode(NEW_PASSWORD)).thenReturn("new-bcrypt-hash");

        service.confirmReset(RAW_TOKEN, NEW_PASSWORD);

        verify(passwordPolicy).validateForRegistration(NEW_PASSWORD);
        verify(tokenRepository).consumeIfValid(eq(USER_ID), anyString(), any(Instant.class));
        assertEquals("new-bcrypt-hash", user.getPassword());
        assertNotNull(user.getPasswordChangedAt());
        verify(authenticationSessionService).revokeAllSessions(
                USER_ID, SessionRevocationReason.PASSWORD_RESET);
    }

    @Test
    void malformedTokenDoesNotLookUpAnAccount() {
        assertThrows(IllegalArgumentException.class,
                () -> service.confirmReset("invalid", NEW_PASSWORD));

        verifyNoInteractions(tokenRepository, userRepository, authenticationSessionService);
    }

    @Test
    void unchangedPasswordDoesNotSaveCredentialsOrRevokeSessions() {
        User user = activeUser();
        when(tokenRepository.findByTokenHash(anyString())).thenReturn(Optional.of(token()));
        when(userRepository.findByIdForUpdate(USER_ID)).thenReturn(Optional.of(user));
        when(tokenRepository.consumeIfValid(eq(USER_ID), anyString(), any(Instant.class)))
                .thenReturn(1);
        when(passwordEncoder.matches(NEW_PASSWORD, "old-bcrypt-hash")).thenReturn(true);

        assertThrows(IllegalArgumentException.class,
                () -> service.confirmReset(RAW_TOKEN, NEW_PASSWORD));

        verify(tokenRepository).consumeIfValid(eq(USER_ID), anyString(), any(Instant.class));
        verify(passwordEncoder, never()).encode(anyString());
        verifyNoInteractions(authenticationSessionService);
        assertEquals("old-bcrypt-hash", user.getPassword());
        assertNull(user.getPasswordChangedAt());
    }

    @Test
    void expiredTokenCannotChangePassword() {
        User user = activeUser();
        PasswordResetToken expiredToken = token();
        expiredToken.setExpiresAt(Instant.now().minusSeconds(1));
        when(tokenRepository.findByTokenHash(anyString())).thenReturn(Optional.of(expiredToken));
        when(userRepository.findByIdForUpdate(USER_ID)).thenReturn(Optional.of(user));

        assertThrows(IllegalArgumentException.class,
                () -> service.confirmReset(RAW_TOKEN, NEW_PASSWORD));

        assertEquals("old-bcrypt-hash", user.getPassword());
        verifyNoInteractions(authenticationSessionService);
    }

    @Test
    void replacedTokenCannotChangePassword() {
        User user = activeUser();
        when(tokenRepository.findByTokenHash(anyString())).thenReturn(Optional.of(token()));
        when(userRepository.findByIdForUpdate(USER_ID)).thenReturn(Optional.of(user));

        assertThrows(IllegalArgumentException.class,
                () -> service.confirmReset(RAW_TOKEN, NEW_PASSWORD));

        assertEquals("old-bcrypt-hash", user.getPassword());
        verifyNoInteractions(authenticationSessionService);
    }

    @Test
    void usedTokenCannotResetPasswordAgain() {
        User user = activeUser();
        when(tokenRepository.findByTokenHash(anyString()))
                .thenReturn(Optional.of(token()), Optional.empty());
        when(userRepository.findByIdForUpdate(USER_ID)).thenReturn(Optional.of(user));
        when(tokenRepository.consumeIfValid(eq(USER_ID), anyString(), any(Instant.class)))
                .thenReturn(1);
        when(passwordEncoder.encode(NEW_PASSWORD)).thenReturn("new-bcrypt-hash");

        service.confirmReset(RAW_TOKEN, NEW_PASSWORD);
        assertThrows(IllegalArgumentException.class,
                () -> service.confirmReset(RAW_TOKEN, NEW_PASSWORD));

        verify(authenticationSessionService).revokeAllSessions(
                USER_ID, SessionRevocationReason.PASSWORD_RESET);
    }

    private User activeUser() {
        return User.builder()
                .id(USER_ID)
                .email(EMAIL)
                .password("old-bcrypt-hash")
                .accountStatus(AccountStatus.ACTIVE)
                .build();
    }

    private PasswordResetToken token() {
        return PasswordResetToken.builder()
                .userId(USER_ID)
                .tokenHash("f".repeat(64))
                .issuedAt(Instant.now().minus(Duration.ofMinutes(2)))
                .expiresAt(Instant.now().plus(Duration.ofMinutes(15)))
                .build();
    }
}
