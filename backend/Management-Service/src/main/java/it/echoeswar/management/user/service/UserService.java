package it.echoeswar.management.user.service;

import it.echoeswar.management.collection.entity.UserAvatar;
import it.echoeswar.management.collection.entity.UserAvatarId;
import it.echoeswar.management.collection.repository.UserAvatarRepository;
import it.echoeswar.management.common.exception.ResourceConflictException;
import it.echoeswar.management.common.exception.ResourceNotFoundException;
import it.echoeswar.management.common.utils.FormatterString;
import it.echoeswar.management.credit.entity.CreditWallet;
import it.echoeswar.management.credit.repository.CreditWalletRepository;
import it.echoeswar.management.game.config.MatchmakingProperties;
import it.echoeswar.management.game.entity.PlayerRating;
import it.echoeswar.management.game.repository.PlayerRatingRepository;
import it.echoeswar.management.security.auth.dto.request.RegisterRequest;
import it.echoeswar.management.security.auth.dto.response.UserResponse;
import it.echoeswar.management.security.auth.password.PasswordPolicy;
import it.echoeswar.management.security.userdetails.CustomUserDetails;
import it.echoeswar.management.user.entity.Role;
import it.echoeswar.management.user.entity.User;
import it.echoeswar.management.user.exception.AccountConflictException;
import it.echoeswar.management.user.payload.response.UserSearchResponse;
import it.echoeswar.management.user.enumerated.AccountStatus;
import it.echoeswar.management.user.enumerated.RoleName;
import it.echoeswar.management.user.repository.RoleRepository;
import it.echoeswar.management.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * Manages account registration and authenticated user-profile operations.
 */
@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;
    private final UserAvatarRepository userAvatarRepository;
    private final RoleRepository roleRepository;
    private final PasswordPolicy passwordPolicy;
    private final PasswordEncoder passwordEncoder;
    private final CreditWalletRepository creditWalletRepository;
    private final PlayerRatingRepository playerRatingRepository;
    private final MatchmakingProperties matchmakingProperties;

    /**
     * Registers an active account with the default user role, wallet, and player rating.
     *
     * <p>The email is normalized before uniqueness checks and persistence, and the password is
     * validated and encoded before it is stored. The initial rating uses the configured
     * matchmaking MMR and is persisted in the same transaction as the account and wallet.
     * The database constraint remains the final protection against concurrent duplicate
     * registrations; its violation is exposed as the same domain conflict returned by the
     * pre-check.</p>
     */
    @Transactional
    public UserResponse register(RegisterRequest request) {

        String normalizedEmail = FormatterString.normalizeEmail(request.email());

        passwordPolicy.validateForRegistration(request.password());

        if (userRepository.existsByUsername(request.username()) ||
                userRepository.existsByEmailIgnoreCase(normalizedEmail))
            throw new AccountConflictException();


        Role userRole = roleRepository.findByRoleName(RoleName.ROLE_USER)
                .orElseThrow(() -> new IllegalStateException(
                        "Default user role is not configured."
                ));

        User user = User.builder()
                .username(request.username())
                .email(normalizedEmail)
                .password(passwordEncoder.encode(request.password()))
                .accountStatus(AccountStatus.ACTIVE)
                .passwordChangedAt(Instant.now())
                .role(userRole)
                .build();
        try {
            User savedUser = userRepository.saveAndFlush(user);
            // TODO: gestire il credit wallet in un suo try/catch in modo che non generi ambiguità in casi di errore
            creditWalletRepository.saveAndFlush(CreditWallet.builder()
                    .user(savedUser)
                    .build());
            // @MapsId copies the saved user's identifier when the new rating is persisted.
            playerRatingRepository.saveAndFlush(PlayerRating.builder()
                    .user(savedUser)
                    .mmr(matchmakingProperties.getInitialMmr())
                    .build());

            return UserResponse.toUserResponse(savedUser);
        } catch (DataIntegrityViolationException exception) {
            throw new AccountConflictException();
        }
    }

    /**
     * Retrieves an account only for that account's owner or an administrator.
     */
    @Transactional(readOnly = true)
    public UserResponse getUserById(CustomUserDetails user) {
        return userRepository.findByIdWithRole(user.getId())
                .map(UserResponse::toUserResponse)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "User",
                        "id",
                        user.getId()
                ));
    }

    /**
     * Finds visible active accounts whose username contains the supplied fragment.
     */
    @Transactional(readOnly = true)
    public List<UserSearchResponse> searchUsersByUsername(String username) {
        return userRepository.findAllVisibleByUsernameLike(
                        username,
                        AccountStatus.ACTIVE
                )
                .stream()
                .map(UserSearchResponse::from)
                .toList();
    }

    /**
     * Selects an avatar already unlocked by the authenticated user.
     *
     * <p>Both rows are locked while the selection is changed. The ownership check gives the
     * caller a useful validation error, while the composite foreign key on {@code users} is the
     * final integrity guarantee at database level.</p>
     */
    // TODO: da rivedere metodo per lezione dell'avatar
    @PreAuthorize("#p0 == authentication.principal.id")
    @Transactional
    public UserResponse selectAvatar(UUID userId, Long avatarId) {
        Objects.requireNonNull(userId, "userId must not be null");
        Objects.requireNonNull(avatarId, "avatarId must not be null");

        if (avatarId <= 0) {
            throw new IllegalArgumentException("avatarId must be positive");
        }

        User user = userRepository.findByIdForUpdate(userId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "User",
                        "id",
                        userId
                ));

        UserAvatar userAvatar = userAvatarRepository.findByIdForUpdate(
                        new UserAvatarId(userId, avatarId)
                )
                .orElseThrow(() -> new IllegalArgumentException(
                        "Selected avatar is not unlocked by the user."
                ));

        user.setSelectedAvatar(userAvatar.getAvatar());

        return UserResponse.toUserResponse(user);
    }

}
