package it.echoeswar.management.security.auth.service;

import it.echoeswar.management.security.auth.dto.request.ChangePasswordRequest;
import it.echoeswar.management.security.auth.password.PasswordPolicy;
import it.echoeswar.management.security.auth.password.repository.PasswordResetTokenRepository;
import it.echoeswar.management.security.jwt.service.JwtTokenService;
import it.echoeswar.management.security.session.enumerated.SessionRevocationReason;
import it.echoeswar.management.security.session.service.AuthenticationSessionService;
import it.echoeswar.management.security.userdetails.CustomUserDetailsService;
import it.echoeswar.management.user.entity.User;
import it.echoeswar.management.user.enumerated.AccountStatus;
import it.echoeswar.management.user.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthenticationServicePasswordChangeTest {

    private static final UUID USER_ID = UUID.fromString("00000000-0000-0000-0000-000000000034");

    @Mock private AuthenticationManager authenticationManager;
    @Mock private PasswordPolicy passwordPolicy;
    @Mock private UserRepository userRepository;
    @Mock private AuthenticationSessionService authenticationSessionService;
    @Mock private JwtTokenService jwtTokenService;
    @Mock private CustomUserDetailsService customUserDetailsService;
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private PasswordResetTokenRepository passwordResetTokenRepository;

    @Test
    void authenticatedPasswordChangeInvalidatesOutstandingResetLink() {
        User user = User.builder()
                .id(USER_ID)
                .password("old-bcrypt-hash")
                .accountStatus(AccountStatus.ACTIVE)
                .build();
        ChangePasswordRequest request = new ChangePasswordRequest(
                "current-password", "different-new-password");
        when(userRepository.findByIdForUpdate(USER_ID)).thenReturn(Optional.of(user));
        when(passwordEncoder.matches(request.currentPassword(), "old-bcrypt-hash")).thenReturn(true);
        when(passwordEncoder.encode(request.newPassword())).thenReturn("new-bcrypt-hash");

        AuthenticationService service = new AuthenticationService(
                authenticationManager,
                passwordPolicy,
                userRepository,
                authenticationSessionService,
                jwtTokenService,
                customUserDetailsService,
                passwordEncoder,
                passwordResetTokenRepository
        );
        service.changePassword(USER_ID, request);

        verify(passwordPolicy).validateForRegistration(request.newPassword());
        verify(passwordResetTokenRepository).deleteByUserId(USER_ID);
        verify(authenticationSessionService).revokeAllSessions(USER_ID,
                SessionRevocationReason.PASSWORD_CHANGE);
        assertEquals("new-bcrypt-hash", user.getPassword());
        assertNotNull(user.getPasswordChangedAt());
    }
}
