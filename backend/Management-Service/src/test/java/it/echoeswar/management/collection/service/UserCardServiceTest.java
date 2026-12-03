package it.echoeswar.management.collection.service;

import it.echoeswar.management.catalog.entity.Card;
import it.echoeswar.management.catalog.entity.Faction;
import it.echoeswar.management.catalog.entity.School;
import it.echoeswar.management.catalog.entity.Tier;
import it.echoeswar.management.catalog.enumerated.EchoesCode;
import it.echoeswar.management.catalog.enumerated.SchoolCode;
import it.echoeswar.management.catalog.enumerated.TierCode;
import it.echoeswar.management.catalog.payload.response.CardResponse;
import it.echoeswar.management.collection.entity.UserCard;
import it.echoeswar.management.collection.entity.UserCardId;
import it.echoeswar.management.collection.repository.UserCardRepository;
import it.echoeswar.management.mission.service.MissionService;
import it.echoeswar.management.security.userdetails.CustomUserDetails;
import it.echoeswar.management.user.entity.User;
import it.echoeswar.management.user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserCardServiceTest {

    private static final UUID USER_ID = UUID.fromString("00000000-0000-0000-0000-000000000001");

    @Mock
    private UserCardRepository userCardRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private MissionService missionService;
    @Mock
    private CustomUserDetails customUserDetails;

    private UserCardService userCardService;

    @BeforeEach
    void setUp() {
        userCardService = new UserCardService(userCardRepository, userRepository, missionService);
        org.mockito.Mockito.lenient().when(customUserDetails.getId()).thenReturn(USER_ID);
    }

    @Test
    void getUserCollectionReturnsMappedPageAndPaginationMetadata() {
        UserCard userCard = sampleUserCard();
        Page<UserCard> page = new PageImpl<>(List.of(userCard), PageRequest.of(1, 5), 6);
        when(userCardRepository.findAllByUserId(eq(USER_ID), any(Pageable.class))).thenReturn(page);

        Map<String, Object> response = userCardService.getUserCollection(
                customUserDetails, 1, 5, "card.nameIt", "asc"
        );

        ArgumentCaptor<Pageable> captor = ArgumentCaptor.forClass(Pageable.class);
        verify(userCardRepository).findAllByUserId(eq(USER_ID), captor.capture());
        Pageable pageable = captor.getValue();
        assertEquals(1, pageable.getPageNumber());
        assertEquals(5, pageable.getPageSize());
        assertEquals(Sort.by(Sort.Direction.ASC, "card.nameIt"), pageable.getSort());

        assertEquals(2, response.get("totalPages"));
        assertEquals(6L, response.get("totalElements"));
        assertEquals(1, response.get("currentPage"));

        @SuppressWarnings("unchecked")
        List<CardResponse> content = (List<CardResponse>) response.get("content");
        assertEquals(1, content.size());
        assertEquals(42L, content.getFirst().id());
        assertEquals(3, content.getFirst().quantity());
    }

    @Test
    void getUserCollectionReturnsEmptyPage() {
        Page<UserCard> page = new PageImpl<>(List.of(), PageRequest.of(0, 10), 0);
        when(userCardRepository.findAllByUserId(eq(USER_ID), any(Pageable.class))).thenReturn(page);

        Map<String, Object> response = userCardService.getUserCollection(
                customUserDetails, 0, 10, "card.id", "desc"
        );

        assertTrue(((List<?>) response.get("content")).isEmpty());
        assertEquals(0, response.get("totalPages"));
        assertEquals(0L, response.get("totalElements"));
        assertEquals(0, response.get("currentPage"));
    }

    @Test
    void getUserCollectionRejectsInvalidSortDirection() {
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> userCardService.getUserCollection(customUserDetails, 0, 10, "card.id", "invalid")
        );

        assertTrue(exception.getMessage().contains("INVALID"));
        verifyNoInteractions(userCardRepository);
    }

    @Test
    void addCardsToCollectionPerformsUpsertAndNotifiesMissionService() {
        Map<Long, Integer> quantities = new LinkedHashMap<>();
        quantities.put(42L, 3);
        quantities.put(84L, 1);

        userCardService.addCardsToCollection(USER_ID, quantities);

        verify(userCardRepository).incrementQuantity(USER_ID, 42L, 3);
        verify(userCardRepository).incrementQuantity(USER_ID, 84L, 1);
        verify(missionService).recordCollectionChanged(USER_ID);
    }

    @Test
    void addCardsToCollectionRejectsNullQuantityBeforeAnyUpsert() {
        Map<Long, Integer> quantities = new LinkedHashMap<>();
        quantities.put(42L, null);

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> userCardService.addCardsToCollection(USER_ID, quantities)
        );

        assertEquals("Card quantity must be positive.", exception.getMessage());
        verify(userCardRepository, never()).incrementQuantity(any(), any(Long.class), any(Integer.class));
        verifyNoInteractions(missionService);
    }

    @Test
    void addCardsToCollectionRejectsZeroOrNegativeQuantity() {
        assertThrows(
                IllegalArgumentException.class,
                () -> userCardService.addCardsToCollection(USER_ID, Map.of(42L, 0))
        );
        assertThrows(
                IllegalArgumentException.class,
                () -> userCardService.addCardsToCollection(USER_ID, Map.of(42L, -2))
        );

        verify(userCardRepository, never()).incrementQuantity(any(), any(Long.class), any(Integer.class));
        verifyNoInteractions(missionService);
    }

    private UserCard sampleUserCard() {
        Card card = Card.builder()
                .id(42L)
                .code("DOM01")
                .nameIt("guardiano")
                .nameEn("guardian")
                .attack((byte) 2)
                .defense((byte) 4)
                .playCost((byte) 3)
                .faction(Faction.builder()
                        .id((byte) 1)
                        .code(EchoesCode.DOMINION)
                        .nameIt("dominio")
                        .nameEn("dominion")
                        .colorHex("#8B0000")
                        .build())
                .school(School.builder()
                        .id((byte) 2)
                        .code(SchoolCode.MAGE)
                        .nameIt("mago")
                        .nameEn("mage")
                        .build())
                .tier(Tier.builder()
                        .id((byte) 1)
                        .code(TierCode.COMMON)
                        .nameIt("comune")
                        .nameEn("common")
                        .level(1)
                        .build())
                .build();

        return UserCard.builder()
                .id(new UserCardId(USER_ID, 42L))
                .user(User.builder().id(USER_ID).build())
                .card(card)
                .quantity(3)
                .reservedQuantity(0)
                .build();
    }
}
