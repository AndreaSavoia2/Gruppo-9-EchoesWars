package it.echoeswar.management.security.userdetails;

import it.echoeswar.management.user.entity.Role;
import it.echoeswar.management.user.entity.User;
import it.echoeswar.management.user.enumerated.AccountStatus;
import it.echoeswar.management.user.enumerated.RoleName;
import it.echoeswar.management.user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CustomUserDetailsServiceTest {

    private static final UUID USER_ID = UUID.fromString("00000000-0000-0000-0000-000000000001");

    @Mock
    private UserRepository userRepository;

    private CustomUserDetailsService service;

    @BeforeEach
    void setUp() {
        service = new CustomUserDetailsService(userRepository);
    }

    @Test
    void loadUserByUsernameMapsPasswordAuthenticationPrincipal() {
        User user = activeUser();
        when(userRepository.findByEmailIgnoreCaseWithRole("Player@EchoesWar.test"))
                .thenReturn(Optional.of(user));

        CustomUserDetails details = service.loadUserByUsername("Player@EchoesWar.test");

        verify(userRepository).findByEmailIgnoreCaseWithRole("Player@EchoesWar.test");
        assertEquals(USER_ID, details.getId());
        assertEquals("player@echoeswar.test", details.getEmail());
        assertEquals("player@echoeswar.test", details.getUsername());
        assertEquals("password-hash", details.getPassword());
        assertEquals("ROLE_USER", details.getAuthorities().iterator().next().getAuthority());
        assertTrue(details.isEnabled());
        assertTrue(details.isAccountNonLocked());
    }

    @Test
    void loadUserByUsernameRejectsUnknownEmail() {
        when(userRepository.findByEmailIgnoreCaseWithRole("missing@echoeswar.test"))
                .thenReturn(Optional.empty());

        UsernameNotFoundException exception = assertThrows(
                UsernameNotFoundException.class,
                () -> service.loadUserByUsername("missing@echoeswar.test")
        );

        assertEquals("Invalid email or password.", exception.getMessage());
    }

    @Test
    void loadUserByIdMapsJwtAuthenticationPrincipalWithoutPassword() {
        User user = activeUser();
        when(userRepository.findByIdWithRole(USER_ID)).thenReturn(Optional.of(user));

        CustomUserDetails details = service.loadUserById(USER_ID);

        verify(userRepository).findByIdWithRole(USER_ID);
        assertEquals(USER_ID, details.getId());
        assertEquals("player@echoeswar.test", details.getEmail());
        assertEquals(null, details.getPassword());
        assertEquals("ROLE_USER", details.getAuthorities().iterator().next().getAuthority());
    }

    @Test
    void loadUserByIdRejectsUnavailableUser() {
        UUID missingId = UUID.fromString("00000000-0000-0000-0000-000000000099");
        when(userRepository.findByIdWithRole(missingId)).thenReturn(Optional.empty());

        UsernameNotFoundException exception = assertThrows(
                UsernameNotFoundException.class,
                () -> service.loadUserById(missingId)
        );

        assertEquals("Authenticated user is no longer available.", exception.getMessage());
    }

    @Test
    void principalReflectsDeletedAndBannedUsers() {
        User deletedBanned = activeUser();
        deletedBanned.setDeletedAt(Instant.parse("2026-12-01T10:00:00Z"));
        deletedBanned.setAccountStatus(AccountStatus.BANNED);
        when(userRepository.findByIdWithRole(USER_ID)).thenReturn(Optional.of(deletedBanned));

        CustomUserDetails details = service.loadUserById(USER_ID);

        assertTrue(details.isDeleted());
        assertFalse(details.isEnabled());
        assertFalse(details.isAccountNonLocked());
    }

    private User activeUser() {
        return User.builder()
                .id(USER_ID)
                .email("player@echoeswar.test")
                .password("password-hash")
                .accountStatus(AccountStatus.ACTIVE)
                .role(new Role(RoleName.ROLE_USER))
                .build();
    }
}
