package it.echoeswar.management.security.session.service;

import it.echoeswar.management.security.session.config.RefreshTokenProperties;
import it.echoeswar.management.security.session.dto.response.ActiveSessionResponse;
import it.echoeswar.management.security.session.entity.AuthenticationSession;
import it.echoeswar.management.security.session.entity.RefreshToken;
import it.echoeswar.management.security.session.enumerated.SessionRevocationReason;
import it.echoeswar.management.security.session.exception.InvalidRefreshTokenException;
import it.echoeswar.management.security.session.repository.AuthenticationSessionRepository;
import it.echoeswar.management.security.session.repository.RefreshTokenRepository;
import it.echoeswar.management.security.session.token.GeneratedRefreshToken;
import it.echoeswar.management.security.session.token.IssuedRefreshToken;
import it.echoeswar.management.security.session.token.RefreshTokenGenerator;
import it.echoeswar.management.security.session.token.RefreshTokenRotationResult;
import it.echoeswar.management.user.entity.User;
import it.echoeswar.management.user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthenticationSessionServiceTest {

    private static final UUID USER_ID = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private static final UUID SESSION_ID = UUID.fromString("00000000-0000-0000-0000-000000000002");

    @Mock private AuthenticationSessionRepository authenticationSessionRepository;
    @Mock private RefreshTokenRepository refreshTokenRepository;
    @Mock private RefreshTokenGenerator refreshTokenGenerator;
    @Mock private UserRepository userRepository;

    private AuthenticationSessionService service;

    @BeforeEach
    void setUp() {
        service = new AuthenticationSessionService(
                authenticationSessionRepository,
                refreshTokenRepository,
                refreshTokenGenerator,
                new RefreshTokenProperties(Duration.ofDays(30)),
                userRepository
        );
    }

    @Test
    void createSessionStoresSessionAndFirstRefreshToken() {
        User userReference = User.builder().id(USER_ID).build();
        GeneratedRefreshToken generated = new GeneratedRefreshToken("raw-token", "token-hash");
        when(userRepository.getReferenceById(USER_ID)).thenReturn(userReference);
        when(refreshTokenGenerator.generate()).thenReturn(generated);
        when(authenticationSessionRepository.save(any(AuthenticationSession.class))).thenAnswer(invocation -> {
            AuthenticationSession session = invocation.getArgument(0);
            session.setId(SESSION_ID);
            return session;
        });

        IssuedRefreshToken issued = service.createSession(USER_ID, "127.0.0.1", "unit-test-agent");

        assertEquals(SESSION_ID, issued.sessionId());
        assertEquals("raw-token", issued.rawToken());
        assertTrue(issued.expiresAt().isAfter(Instant.now()));

        ArgumentCaptor<AuthenticationSession> sessionCaptor = ArgumentCaptor.forClass(AuthenticationSession.class);
        verify(authenticationSessionRepository).save(sessionCaptor.capture());
        assertEquals(userReference, sessionCaptor.getValue().getUser());
        assertEquals("127.0.0.1", sessionCaptor.getValue().getIpAddress());

        ArgumentCaptor<RefreshToken> tokenCaptor = ArgumentCaptor.forClass(RefreshToken.class);
        verify(refreshTokenRepository).save(tokenCaptor.capture());
        assertEquals("token-hash", tokenCaptor.getValue().getTokenHash());
        assertEquals(SESSION_ID, tokenCaptor.getValue().getSession().getId());
    }

    @Test
    void createSessionRejectsNullUserId() {
        assertThrows(NullPointerException.class,
                () -> service.createSession(null, "127.0.0.1", "agent"));
        verifyNoInteractions(userRepository, authenticationSessionRepository, refreshTokenRepository);
    }

    @Test
    void revokeSessionRevokesSessionAndTokenFamily() {
        AuthenticationSession session = AuthenticationSession.builder().id(SESSION_ID).build();
        when(authenticationSessionRepository.findActiveByIdAndUserIdForUpdate(
                eq(SESSION_ID), eq(USER_ID), any(Instant.class)))
                .thenReturn(Optional.of(session));
        when(authenticationSessionRepository.revokeActiveSessionByIdAndUserId(
                eq(SESSION_ID), eq(USER_ID), any(Instant.class),
                eq(SessionRevocationReason.LOGOUT), any(Instant.class)))
                .thenReturn(1);

        service.revokeSession(USER_ID, SESSION_ID, SessionRevocationReason.LOGOUT);

        verify(refreshTokenRepository).revokeTokensBySessionId(eq(SESSION_ID), any(Instant.class));
    }

    @Test
    void revokeSessionIsNoOpWhenSessionIsInactive() {
        when(authenticationSessionRepository.findActiveByIdAndUserIdForUpdate(
                eq(SESSION_ID), eq(USER_ID), any(Instant.class)))
                .thenReturn(Optional.empty());

        service.revokeSession(USER_ID, SESSION_ID, SessionRevocationReason.LOGOUT);

        verify(authenticationSessionRepository, never()).revokeActiveSessionByIdAndUserId(
                any(), any(), any(), any(), any());
        verifyNoInteractions(refreshTokenRepository);
    }

    @Test
    void revokeAllSessionsRevokesAllFamilies() {
        UUID secondSessionId = UUID.fromString("00000000-0000-0000-0000-000000000003");
        AuthenticationSession first = AuthenticationSession.builder().id(SESSION_ID).build();
        AuthenticationSession second = AuthenticationSession.builder().id(secondSessionId).build();
        when(authenticationSessionRepository.findActiveByUserIdForUpdate(eq(USER_ID), any(Instant.class)))
                .thenReturn(List.of(first, second));
        when(authenticationSessionRepository.revokeActiveSessionsByIdsAndUserId(
                eq(List.of(SESSION_ID, secondSessionId)), eq(USER_ID), any(Instant.class),
                eq(SessionRevocationReason.PASSWORD_CHANGE), any(Instant.class)))
                .thenReturn(2);

        service.revokeAllSessions(USER_ID, SessionRevocationReason.PASSWORD_CHANGE);

        verify(refreshTokenRepository).revokeTokensBySessionIds(
                eq(List.of(SESSION_ID, secondSessionId)), any(Instant.class));
    }

    @Test
    void isSessionActiveReportsRepositoryResult() {
        when(authenticationSessionRepository.findActiveByIdAndUserId(
                eq(SESSION_ID), eq(USER_ID), any(Instant.class)))
                .thenReturn(Optional.of(AuthenticationSession.builder().id(SESSION_ID).build()));

        assertTrue(service.isSessionActive(USER_ID, SESSION_ID));

        when(authenticationSessionRepository.findActiveByIdAndUserId(
                eq(SESSION_ID), eq(USER_ID), any(Instant.class)))
                .thenReturn(Optional.empty());

        assertFalse(service.isSessionActive(USER_ID, SESSION_ID));
    }

    @Test
    void rotateRefreshTokenCreatesReplacementAndLinksIt() {
        UUID presentedTokenId = UUID.fromString("00000000-0000-0000-0000-000000000010");
        UUID replacementTokenId = UUID.fromString("00000000-0000-0000-0000-000000000011");
        User user = User.builder().id(USER_ID).build();
        AuthenticationSession session = AuthenticationSession.builder()
                .id(SESSION_ID).user(user).build();
        RefreshToken presented = RefreshToken.builder()
                .id(presentedTokenId).session(session).tokenHash("old-hash").build();

        when(refreshTokenGenerator.hash("raw-old-token")).thenReturn("old-hash");
        when(refreshTokenRepository.findByTokenHashWithSession("old-hash"))
                .thenReturn(Optional.of(presented));
        when(authenticationSessionRepository.findActiveByIdForUpdate(eq(SESSION_ID), any(Instant.class)))
                .thenReturn(Optional.of(session));
        when(refreshTokenRepository.consumeActiveByTokenHash(eq("old-hash"), any(Instant.class), any(Instant.class)))
                .thenReturn(1);
        when(authenticationSessionRepository.renewActiveSession(
                eq(SESSION_ID), any(Instant.class), any(Instant.class), any(Instant.class)))
                .thenReturn(1);
        when(refreshTokenGenerator.generate())
                .thenReturn(new GeneratedRefreshToken("raw-new-token", "new-hash"));
        when(authenticationSessionRepository.getReferenceById(SESSION_ID)).thenReturn(session);
        when(refreshTokenRepository.save(any(RefreshToken.class))).thenAnswer(invocation -> {
            RefreshToken replacement = invocation.getArgument(0);
            replacement.setId(replacementTokenId);
            return replacement;
        });
        when(refreshTokenRepository.linkReplacement(presentedTokenId, replacementTokenId)).thenReturn(1);

        RefreshTokenRotationResult result = service.rotateRefreshToken("raw-old-token");

        assertEquals(USER_ID, result.userId());
        assertEquals(SESSION_ID, result.issuedRefreshToken().sessionId());
        assertEquals("raw-new-token", result.issuedRefreshToken().rawToken());

        ArgumentCaptor<RefreshToken> captor = ArgumentCaptor.forClass(RefreshToken.class);
        verify(refreshTokenRepository).save(captor.capture());
        assertEquals("new-hash", captor.getValue().getTokenHash());
    }

    @Test
    void rotateRefreshTokenRejectsBlankToken() {
        assertThrows(InvalidRefreshTokenException.class,
                () -> service.rotateRefreshToken("  "));
        verifyNoInteractions(refreshTokenGenerator, refreshTokenRepository, authenticationSessionRepository);
    }

    @Test
    void getActiveSessionsMarksCurrentSession() {
        AuthenticationSession first = AuthenticationSession.builder()
                .id(SESSION_ID)
                .createdAt(Instant.parse("2026-12-01T10:00:00Z"))
                .lastUsedAt(Instant.parse("2026-12-01T10:30:00Z"))
                .expiresAt(Instant.parse("2027-01-01T10:00:00Z"))
                .ipAddress("127.0.0.1")
                .build();
        when(authenticationSessionRepository.findActiveByUserId(eq(USER_ID), any(Instant.class)))
                .thenReturn(List.of(first));

        List<ActiveSessionResponse> result = service.getActiveSessions(USER_ID, SESSION_ID);

        assertEquals(1, result.size());
        assertTrue(result.getFirst().currentSession());
        assertEquals(SESSION_ID, result.getFirst().sessionId());
    }
}
