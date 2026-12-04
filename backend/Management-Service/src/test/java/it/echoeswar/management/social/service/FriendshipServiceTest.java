package it.echoeswar.management.social.service;

import it.echoeswar.management.common.exception.ResourceConflictException;
import it.echoeswar.management.common.exception.ResourceNotFoundException;
import it.echoeswar.management.security.userdetails.CustomUserDetails;
import it.echoeswar.management.social.entity.Friendship;
import it.echoeswar.management.social.enumerated.FriendshipStatus;
import it.echoeswar.management.social.enumerated.TradeStatus;
import it.echoeswar.management.social.payload.response.FriendshipRequestResponse;
import it.echoeswar.management.social.repository.FriendshipRepository;
import it.echoeswar.management.social.repository.TradeRepository;
import it.echoeswar.management.user.entity.User;
import it.echoeswar.management.user.enumerated.AccountStatus;
import it.echoeswar.management.user.payload.response.UserSearchResponse;
import it.echoeswar.management.user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.access.AccessDeniedException;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class FriendshipServiceTest {

    private static final UUID FIRST_USER_ID = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private static final UUID SECOND_USER_ID = UUID.fromString("00000000-0000-0000-0000-000000000002");
    private static final UUID THIRD_USER_ID = UUID.fromString("00000000-0000-0000-0000-000000000003");
    private static final long FRIENDSHIP_ID = 12L;

    @Mock
    private FriendshipRepository friendshipRepository;
    @Mock
    private TradeRepository tradeRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private CustomUserDetails customUserDetails;

    private FriendshipService friendshipService;
    private Friendship friendship;

    @BeforeEach
    void setUp() {
        friendshipService = new FriendshipService(friendshipRepository, tradeRepository, userRepository);
        friendship = acceptedFriendship();
    }

    @ParameterizedTest
    @EnumSource(value = FriendshipStatus.class, names = {"REJECTED", "REMOVED"})
    void sendFriendRequestAllowsANewRequestAfterAnInactiveRelationship(FriendshipStatus previousStatus) {
        arrangeSecondUserRequestingFirstUser();
        when(friendshipRepository.existsByFirstUser_IdAndSecondUser_IdAndStatusIn(
                eq(FIRST_USER_ID), eq(SECOND_USER_ID), anyList()
        )).thenAnswer(invocation -> {
            List<FriendshipStatus> statuses = invocation.getArgument(2);
            return statuses.contains(previousStatus);
        });
        when(friendshipRepository.saveAndFlush(any(Friendship.class))).thenAnswer(invocation -> {
            Friendship newRequest = invocation.getArgument(0);
            newRequest.setId(FRIENDSHIP_ID + 1);
            newRequest.setRequestedAt(LocalDateTime.of(2026, 11, 28, 10, 0));
            return newRequest;
        });

        FriendshipRequestResponse response = friendshipService.sendFriendRequest(customUserDetails, "first");

        assertEquals(Long.valueOf(FRIENDSHIP_ID + 1), response.id());
        assertEquals(FriendshipStatus.PENDING, response.status());
        assertEquals(SECOND_USER_ID, response.requesterUserId());
        verify(friendshipRepository).existsByFirstUser_IdAndSecondUser_IdAndStatusIn(
                eq(FIRST_USER_ID),
                eq(SECOND_USER_ID),
                argThat(statuses -> statuses.size() == 2
                        && statuses.contains(FriendshipStatus.PENDING)
                        && statuses.contains(FriendshipStatus.ACCEPTED))
        );
        verify(friendshipRepository).saveAndFlush(argThat(newRequest ->
                newRequest.getFirstUser().getId().equals(FIRST_USER_ID)
                        && newRequest.getSecondUser().getId().equals(SECOND_USER_ID)
                        && newRequest.getRequestedByUser().getId().equals(SECOND_USER_ID)
                        && newRequest.getStatus() == FriendshipStatus.PENDING
        ));
    }

    @ParameterizedTest
    @EnumSource(value = FriendshipStatus.class, names = {"PENDING", "ACCEPTED"})
    void sendFriendRequestRejectsAnExistingActiveRelationship(FriendshipStatus previousStatus) {
        arrangeSecondUserRequestingFirstUser();
        when(friendshipRepository.existsByFirstUser_IdAndSecondUser_IdAndStatusIn(
                eq(FIRST_USER_ID), eq(SECOND_USER_ID), anyList()
        )).thenAnswer(invocation -> {
            List<FriendshipStatus> statuses = invocation.getArgument(2);
            return statuses.contains(previousStatus);
        });

        assertThrows(
                ResourceConflictException.class,
                () -> friendshipService.sendFriendRequest(customUserDetails, "first")
        );

        verify(friendshipRepository).existsByFirstUser_IdAndSecondUser_IdAndStatusIn(
                eq(FIRST_USER_ID),
                eq(SECOND_USER_ID),
                argThat(statuses -> statuses.size() == 2
                        && statuses.contains(FriendshipStatus.PENDING)
                        && statuses.contains(FriendshipStatus.ACCEPTED))
        );
        verify(friendshipRepository, never()).saveAndFlush(any(Friendship.class));
    }

    @Test
    void sendFriendRequestReportsAConflictWhenTheActivePairIndexRejectsAnInsert() {
        arrangeSecondUserRequestingFirstUser();
        when(friendshipRepository.saveAndFlush(any(Friendship.class)))
                .thenThrow(new DataIntegrityViolationException("ux_friendships_active_pair"));

        assertThrows(
                ResourceConflictException.class,
                () -> friendshipService.sendFriendRequest(customUserDetails, "first")
        );
    }

    @Test
    void sendFriendRequestPropagatesUnrelatedIntegrityViolations() {
        arrangeSecondUserRequestingFirstUser();
        DataIntegrityViolationException failure = new DataIntegrityViolationException("unrelated constraint");
        when(friendshipRepository.saveAndFlush(any(Friendship.class))).thenThrow(failure);

        assertSame(failure, assertThrows(
                DataIntegrityViolationException.class,
                () -> friendshipService.sendFriendRequest(customUserDetails, "first")
        ));
    }

    @Test
    void removeFriendshipMarksAnAcceptedRelationshipAsRemovedWhenNoTradeIsPending() {
        when(customUserDetails.getId()).thenReturn(FIRST_USER_ID);
        when(friendshipRepository.findByIdForUpdate(FRIENDSHIP_ID))
                .thenReturn(Optional.of(friendship));
        when(tradeRepository.existsByFriendship_IdAndStatus(FRIENDSHIP_ID, TradeStatus.PENDING))
                .thenReturn(false);

        FriendshipRequestResponse response = friendshipService.removeFriendship(
                customUserDetails,
                FRIENDSHIP_ID
        );

        assertEquals(FriendshipStatus.REMOVED, friendship.getStatus());
        assertNotNull(friendship.getRemovedAt());
        assertEquals(FriendshipStatus.REMOVED, response.status());
        verify(tradeRepository).existsByFriendship_IdAndStatus(FRIENDSHIP_ID, TradeStatus.PENDING);
    }

    @Test
    void removeFriendshipRejectsARequestWhenATradeIsPending() {
        when(customUserDetails.getId()).thenReturn(FIRST_USER_ID);
        when(friendshipRepository.findByIdForUpdate(FRIENDSHIP_ID))
                .thenReturn(Optional.of(friendship));
        when(tradeRepository.existsByFriendship_IdAndStatus(FRIENDSHIP_ID, TradeStatus.PENDING))
                .thenReturn(true);

        assertThrows(
                ResourceConflictException.class,
                () -> friendshipService.removeFriendship(customUserDetails, FRIENDSHIP_ID)
        );

        assertEquals(FriendshipStatus.ACCEPTED, friendship.getStatus());
        assertNull(friendship.getRemovedAt());
    }

    @Test
    void removeFriendshipRejectsAUserWhoIsNotAParticipant() {
        when(customUserDetails.getId()).thenReturn(THIRD_USER_ID);
        when(friendshipRepository.findByIdForUpdate(FRIENDSHIP_ID))
                .thenReturn(Optional.of(friendship));

        assertThrows(
                AccessDeniedException.class,
                () -> friendshipService.removeFriendship(customUserDetails, FRIENDSHIP_ID)
        );

        verify(tradeRepository, never()).existsByFriendship_IdAndStatus(FRIENDSHIP_ID, TradeStatus.PENDING);
    }

    @Test
    void removeFriendshipAllowsTheOtherParticipant() {
        when(customUserDetails.getId()).thenReturn(SECOND_USER_ID);
        when(friendshipRepository.findByIdForUpdate(FRIENDSHIP_ID))
                .thenReturn(Optional.of(friendship));
        when(tradeRepository.existsByFriendship_IdAndStatus(FRIENDSHIP_ID, TradeStatus.PENDING))
                .thenReturn(false);

        FriendshipRequestResponse response = friendshipService.removeFriendship(
                customUserDetails,
                FRIENDSHIP_ID
        );

        assertEquals(FriendshipStatus.REMOVED, response.status());
    }

    @Test
    void removeFriendshipRequiresAnAcceptedRelationship() {
        when(customUserDetails.getId()).thenReturn(FIRST_USER_ID);
        friendship.setStatus(FriendshipStatus.PENDING);
        when(friendshipRepository.findByIdForUpdate(FRIENDSHIP_ID))
                .thenReturn(Optional.of(friendship));

        assertThrows(
                ResourceConflictException.class,
                () -> friendshipService.removeFriendship(customUserDetails, FRIENDSHIP_ID)
        );

        verify(tradeRepository, never()).existsByFriendship_IdAndStatus(FRIENDSHIP_ID, TradeStatus.PENDING);
    }

    @Test
    void removeFriendshipReturnsNotFoundWhenTheRelationshipDoesNotExist() {
        when(friendshipRepository.findByIdForUpdate(FRIENDSHIP_ID)).thenReturn(Optional.empty());

        assertThrows(
                ResourceNotFoundException.class,
                () -> friendshipService.removeFriendship(customUserDetails, FRIENDSHIP_ID)
        );

        verify(tradeRepository, never()).existsByFriendship_IdAndStatus(FRIENDSHIP_ID, TradeStatus.PENDING);
    }

    @Test
    void getFriendsMapsTheSecondParticipantWhenTheAuthenticatedUserIsCanonicalFirst() {
        when(customUserDetails.getId()).thenReturn(FIRST_USER_ID);
        when(friendshipRepository.findByParticipantUserIdAndStatus(
                FIRST_USER_ID,
                FriendshipStatus.ACCEPTED
        )).thenReturn(List.of(friendship));

        List<UserSearchResponse> friends = friendshipService.getFriends(customUserDetails);

        assertEquals(List.of(new UserSearchResponse(SECOND_USER_ID, "second", friends.getFirst().friendshipId())), friends);
        verify(friendshipRepository).findByParticipantUserIdAndStatus(
                FIRST_USER_ID,
                FriendshipStatus.ACCEPTED
        );
    }

    @Test
    void getFriendsMapsTheFirstParticipantWhenTheAuthenticatedUserIsCanonicalSecond() {
        when(customUserDetails.getId()).thenReturn(SECOND_USER_ID);
        when(friendshipRepository.findByParticipantUserIdAndStatus(
                SECOND_USER_ID,
                FriendshipStatus.ACCEPTED
        )).thenReturn(List.of(friendship));

        List<UserSearchResponse> friends = friendshipService.getFriends(customUserDetails);

        assertEquals(List.of(new UserSearchResponse(FIRST_USER_ID, "first", friends.getFirst().friendshipId())  ), friends);
        verify(friendshipRepository).findByParticipantUserIdAndStatus(
                SECOND_USER_ID,
                FriendshipStatus.ACCEPTED
        );
    }

    @Test
    void getFriendsReturnsAnEmptyListWhenTheAuthenticatedUserHasNoAcceptedFriendships() {
        when(customUserDetails.getId()).thenReturn(FIRST_USER_ID);
        when(friendshipRepository.findByParticipantUserIdAndStatus(
                FIRST_USER_ID,
                FriendshipStatus.ACCEPTED
        )).thenReturn(List.of());

        List<UserSearchResponse> friends = friendshipService.getFriends(customUserDetails);

        assertEquals(List.of(), friends);
        verify(friendshipRepository).findByParticipantUserIdAndStatus(
                FIRST_USER_ID,
                FriendshipStatus.ACCEPTED
        );
    }

    private Friendship acceptedFriendship() {
        User firstUser = User.builder()
                .id(FIRST_USER_ID)
                .username("first")
                .build();
        User secondUser = User.builder()
                .id(SECOND_USER_ID)
                .username("second")
                .build();
        return Friendship.builder()
                .id(FRIENDSHIP_ID)
                .firstUser(firstUser)
                .secondUser(secondUser)
                .requestedByUser(firstUser)
                .status(FriendshipStatus.ACCEPTED)
                .requestedAt(LocalDateTime.of(2026, 11, 27, 10, 0))
                .acceptedAt(LocalDateTime.of(2026, 11, 27, 10, 1))
                .build();
    }

    private void arrangeSecondUserRequestingFirstUser() {
        User firstUser = friendship.getFirstUser();
        User secondUser = friendship.getSecondUser();
        when(customUserDetails.getId()).thenReturn(SECOND_USER_ID);
        when(userRepository.findByUsernameAndAccountStatus("first", AccountStatus.ACTIVE))
                .thenReturn(Optional.of(firstUser));
        when(userRepository.findByIdForUpdate(FIRST_USER_ID)).thenReturn(Optional.of(firstUser));
        when(userRepository.findByIdForUpdate(SECOND_USER_ID)).thenReturn(Optional.of(secondUser));
    }
}
