package it.echoeswar.management.user.service;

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
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

/**
 * Manages account registration and authenticated user-profile operations.
 */
@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordPolicy passwordPolicy;
    private final PasswordEncoder passwordEncoder;
    private final CreditWalletRepository creditWalletRepository;
    private final PlayerRatingRepository playerRatingRepository;
    private final MatchmakingProperties matchmakingProperties;
    private final EmailVerificationService emailVerificationService;

    /**
     * Registers a pending account with the default user role, wallet, and player rating.
     *
     * <p>The email is normalized before uniqueness checks and persistence, and the password is
     * validated and encoded before it is stored. The initial rating uses the configured
     * matchmaking MMR and is persisted in the same transaction as the account, wallet, and
     * single-use verification token. The confirmation email is dispatched after commit.
     * The database constraint remains the final protection against concurrent duplicate
     * registrations; its violation is exposed as the same domain conflict returned by the
     * pre-check.</p>
     *
     * @param request username, email address, and plaintext password supplied at registration
     * @return the newly created account, still awaiting email verification
     * @throws AccountConflictException if the username or email address is already in use
     * @throws IllegalArgumentException if the password does not satisfy the registration policy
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
                .accountStatus(AccountStatus.PENDING_EMAIL_VERIFICATION)
                .passwordChangedAt(Instant.now())
                .role(userRole)
                .build();
        try {
            User savedUser = userRepository.saveAndFlush(user);
            // TODO: Handle wallet persistence errors separately to avoid ambiguous account conflicts.
            creditWalletRepository.saveAndFlush(CreditWallet.builder()
                    .user(savedUser)
                    .build());
            // @MapsId copies the saved user's identifier when the new rating is persisted.
            playerRatingRepository.saveAndFlush(PlayerRating.builder()
                    .user(savedUser)
                    .mmr(matchmakingProperties.getInitialMmr())
                    .build());

            emailVerificationService.issueVerification(savedUser);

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
}
