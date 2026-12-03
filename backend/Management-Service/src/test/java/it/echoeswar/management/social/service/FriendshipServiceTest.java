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
import it.echoeswar.management.user.payload.response.UserSearchResponse;
import it.echoeswar.management.user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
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
}
