package it.echoeswar.management.catalog.service;

import it.echoeswar.management.catalog.entity.Card;
import it.echoeswar.management.catalog.entity.Faction;
import it.echoeswar.management.catalog.entity.School;
import it.echoeswar.management.catalog.entity.Tier;
import it.echoeswar.management.catalog.enumerated.EchoesCode;
import it.echoeswar.management.catalog.enumerated.SchoolCode;
import it.echoeswar.management.catalog.enumerated.TierCode;
import it.echoeswar.management.catalog.payload.response.CardResponse;
import it.echoeswar.management.catalog.repository.CardRepository;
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

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CardServiceTest {

    @Mock
    private CardRepository cardRepository;

    private CardService cardService;

    @BeforeEach
    void setUp() {
        cardService = new CardService(cardRepository);
    }

    @Test
    void getAllCardsReturnsMappedPageAndPaginationMetadata() {
        Card card = sampleCard();
        Page<Card> cardPage = new PageImpl<>(List.of(card), PageRequest.of(1, 5), 6);
        when(cardRepository.findAll(any(Pageable.class))).thenReturn(cardPage);

        Map<String, Object> response = cardService.getAllCards(1, 5, "nameIt", "asc");

        ArgumentCaptor<Pageable> pageableCaptor = ArgumentCaptor.forClass(Pageable.class);
        verify(cardRepository).findAll(pageableCaptor.capture());
        Pageable pageable = pageableCaptor.getValue();
        assertEquals(1, pageable.getPageNumber());
        assertEquals(5, pageable.getPageSize());
        assertEquals(Sort.by(Sort.Direction.ASC, "nameIt"), pageable.getSort());

        assertEquals(2, response.get("totalPages"));
        assertEquals(6L, response.get("totalElements"));
        assertEquals(1, response.get("currentPage"));

        @SuppressWarnings("unchecked")
        List<CardResponse> content = (List<CardResponse>) response.get("content");
        assertEquals(1, content.size());
        assertEquals(42L, content.getFirst().id());
        assertEquals("DOMINION", content.getFirst().echoesCode());
    }

    @Test
    void getAllCardsReturnsEmptyPageMetadata() {
        Page<Card> emptyPage = new PageImpl<>(List.of(), PageRequest.of(0, 10), 0);
        when(cardRepository.findAll(any(Pageable.class))).thenReturn(emptyPage);

        Map<String, Object> response = cardService.getAllCards(0, 10, "id", "desc");

        assertTrue(((List<?>) response.get("content")).isEmpty());
        assertEquals(0, response.get("totalPages"));
        assertEquals(0L, response.get("totalElements"));
        assertEquals(0, response.get("currentPage"));
    }

    @Test
    void getAllCardsRejectsInvalidSortDirection() {
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> cardService.getAllCards(0, 10, "id", "sideways")
        );

        assertTrue(exception.getMessage().contains("SIDEWAYS"));
    }

    private Card sampleCard() {
        return Card.builder()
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
    }
}
