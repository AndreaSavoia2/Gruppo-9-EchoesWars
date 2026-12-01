package it.echoeswar.management.user.service;

import it.echoeswar.management.collection.repository.UserAvatarRepository;
import it.echoeswar.management.credit.repository.CreditWalletRepository;
import it.echoeswar.management.game.config.MatchmakingProperties;
import it.echoeswar.management.game.entity.PlayerRating;
import it.echoeswar.management.game.repository.PlayerRatingRepository;
import it.echoeswar.management.security.auth.dto.request.RegisterRequest;
import it.echoeswar.management.security.auth.dto.response.UserResponse;
import it.echoeswar.management.security.auth.password.PasswordPolicy;
import it.echoeswar.management.user.entity.Role;
import it.echoeswar.management.user.entity.User;
import it.echoeswar.management.user.enumerated.RoleName;
import it.echoeswar.management.user.repository.RoleRepository;
import it.echoeswar.management.user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserServiceRegistrationTest {

    private static final UUID USER_ID = UUID.fromString("00000000-0000-0000-0000-000000000021");
    private static final int INITIAL_MMR = 1250;

    @Mock
    private UserRepository userRepository;
    @Mock
    private UserAvatarRepository userAvatarRepository;
    @Mock
    private RoleRepository roleRepository;
    @Mock
    private PasswordPolicy passwordPolicy;
    @Mock
    private PasswordEncoder passwordEncoder;
    @Mock
    private CreditWalletRepository creditWalletRepository;
    @Mock
    private PlayerRatingRepository playerRatingRepository;
    @Captor
    private ArgumentCaptor<PlayerRating> playerRatingCaptor;

    private UserService userService;

    @BeforeEach
    void setUp() {
        MatchmakingProperties matchmakingProperties = new MatchmakingProperties();
        matchmakingProperties.setInitialMmr(INITIAL_MMR);
        userService = new UserService(
                userRepository,
                userAvatarRepository,
                roleRepository,
                passwordPolicy,
                passwordEncoder,
                creditWalletRepository,
                playerRatingRepository,
                matchmakingProperties
        );
    }

    @Test
    void registrationCreatesPlayerRatingWithConfiguredInitialMmr() {
        RegisterRequest request = new RegisterRequest(
                "new-player",
                "new-player@example.com",
                "correct-password"
        );
        Role userRole = new Role(RoleName.ROLE_USER);

        when(userRepository.existsByUsername(request.username())).thenReturn(false);
        when(userRepository.existsByEmailIgnoreCase(request.email())).thenReturn(false);
        when(roleRepository.findByRoleName(RoleName.ROLE_USER)).thenReturn(Optional.of(userRole));
        when(passwordEncoder.encode(request.password())).thenReturn("encoded-password");
        when(userRepository.saveAndFlush(any(User.class))).thenAnswer(invocation -> {
            User savedUser = invocation.getArgument(0);
            savedUser.setId(USER_ID);
            return savedUser;
        });

        UserResponse response = userService.register(request);

        verify(playerRatingRepository).saveAndFlush(playerRatingCaptor.capture());
        PlayerRating playerRating = playerRatingCaptor.getValue();
        assertEquals(USER_ID, response.id());
        assertNull(playerRating.getUserId());
        assertEquals(USER_ID, playerRating.getUser().getId());
        assertEquals(INITIAL_MMR, playerRating.getMmr());
    }
}
