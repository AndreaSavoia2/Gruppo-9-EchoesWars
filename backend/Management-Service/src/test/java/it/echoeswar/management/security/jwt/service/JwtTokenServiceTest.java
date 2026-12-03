package it.echoeswar.management.security.jwt.service;

import it.echoeswar.management.security.jwt.config.JwtProperties;
import it.echoeswar.management.security.jwt.token.IssuedAccessToken;
import it.echoeswar.management.security.userdetails.CustomUserDetails;
import it.echoeswar.management.user.entity.Role;
import it.echoeswar.management.user.entity.User;
import it.echoeswar.management.user.enumerated.AccountStatus;
import it.echoeswar.management.user.enumerated.RoleName;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;

import java.time.Duration;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class JwtTokenServiceTest {

    private static final UUID USER_ID = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private static final UUID SESSION_ID = UUID.fromString("00000000-0000-0000-0000-000000000002");

    @Mock
    private JwtEncoder jwtEncoder;

    private JwtTokenService jwtTokenService;

    @BeforeEach
    void setUp() {
        JwtProperties properties = new JwtProperties(
                "https://auth.echoeswar.test",
                "echoeswar-api",
                Duration.ofMinutes(15),
                new ByteArrayResource(new byte[0]),
                "unused",
                "unused"
        );
        jwtTokenService = new JwtTokenService(jwtEncoder, properties);
    }

    @Test
    void generateAccessTokenAddsUserSessionAndRoleClaims() {
        CustomUserDetails userDetails = customUserDetails(RoleName.ROLE_USER);
        when(jwtEncoder.encode(any(JwtEncoderParameters.class))).thenAnswer(invocation -> {
            JwtEncoderParameters parameters = invocation.getArgument(0);
            JwtClaimsSet claims = parameters.getClaims();
            return Jwt.withTokenValue("signed-access-token")
                    .header("alg", "RS256")
                    .claims(existing -> existing.putAll(claims.getClaims()))
                    .build();
        });

        IssuedAccessToken issued = jwtTokenService.generateAccessToken(userDetails, SESSION_ID);

        ArgumentCaptor<JwtEncoderParameters> captor = ArgumentCaptor.forClass(JwtEncoderParameters.class);
        verify(jwtEncoder).encode(captor.capture());
        JwtClaimsSet claims = captor.getValue().getClaims();

        assertEquals("signed-access-token", issued.accessToken());
        assertNotNull(issued.expiresAt());
        assertEquals(USER_ID.toString(), claims.getSubject());
        assertEquals("https://auth.echoeswar.test", claims.getIssuer().toString());
        assertEquals(List.of("echoeswar-api"), claims.getAudience());
        assertEquals(SESSION_ID.toString(), claims.getClaim("sid"));
        assertEquals(List.of("ROLE_USER"), claims.getClaim("roles"));
        assertNotNull(claims.getId());
        assertNotNull(claims.getIssuedAt());
        assertNotNull(claims.getExpiresAt());
        assertEquals(Duration.ofMinutes(15), Duration.between(
                claims.getIssuedAt(), claims.getExpiresAt()));
    }

    @Test
    void generateAccessTokenRejectsNullUserDetails() {
        NullPointerException exception = assertThrows(
                NullPointerException.class,
                () -> jwtTokenService.generateAccessToken(null, SESSION_ID)
        );

        assertEquals("userDetails must not be null", exception.getMessage());
        verifyNoInteractions(jwtEncoder);
    }

    @Test
    void generateAccessTokenRejectsNullSessionId() {
        NullPointerException exception = assertThrows(
                NullPointerException.class,
                () -> jwtTokenService.generateAccessToken(customUserDetails(RoleName.ROLE_USER), null)
        );

        assertEquals("sessionId must not be null", exception.getMessage());
        verifyNoInteractions(jwtEncoder);
    }

    private CustomUserDetails customUserDetails(RoleName roleName) {
        User user = User.builder()
                .id(USER_ID)
                .email("player@echoeswar.test")
                .password("password-hash")
                .accountStatus(AccountStatus.ACTIVE)
                .role(new Role(roleName))
                .build();
        return CustomUserDetails.forJwtAuthentication(user);
    }
}
