package it.echoeswar.management.pack.service;

import it.echoeswar.management.pack.entity.GamePackage;
import it.echoeswar.management.pack.payload.response.GamePackageResponse;
import it.echoeswar.management.pack.repository.GamePackageRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GamePackageServiceTest {

    @Mock
    private GamePackageRepository gamePackageRepository;

    private GamePackageService gamePackageService;

    @BeforeEach
    void setUp() {
        gamePackageService = new GamePackageService(gamePackageRepository);
    }

    @Test
    void getAllAvailablePackagesMapsEntitiesToResponses() {
        GamePackage first = GamePackage.builder()
                .id(1L)
                .code("PACK_001")
                .nameIt("Pacchetto base")
                .nameEn("Basic pack")
                .descriptionIt("Descrizione italiana")
                .descriptionEn("English description")
                .active(true)
                .build();
        GamePackage second = GamePackage.builder()
                .id(2L)
                .code("PACK_002")
                .nameIt("Pacchetto raro")
                .nameEn("Rare pack")
                .active(true)
                .build();
        when(gamePackageRepository.findAllByActiveTrueOrderByIdAsc())
                .thenReturn(List.of(first, second));

        List<GamePackageResponse> response = gamePackageService.getAllAvailablePackages();

        verify(gamePackageRepository).findAllByActiveTrueOrderByIdAsc();
        assertEquals(2, response.size());
        assertEquals(1L, response.get(0).id());
        assertEquals("PACK_001", response.get(0).code());
        assertEquals("Pacchetto base", response.get(0).nameIt());
        assertEquals("Basic pack", response.get(0).nameEn());
        assertEquals("Descrizione italiana", response.get(0).descriptionIt());
        assertEquals("English description", response.get(0).descriptionEn());
        assertEquals(2L, response.get(1).id());
        assertEquals("PACK_002", response.get(1).code());
    }

    @Test
    void getAllAvailablePackagesReturnsEmptyListWhenNoPackageIsAvailable() {
        when(gamePackageRepository.findAllByActiveTrueOrderByIdAsc())
                .thenReturn(List.of());

        List<GamePackageResponse> response = gamePackageService.getAllAvailablePackages();

        assertTrue(response.isEmpty());
        verify(gamePackageRepository).findAllByActiveTrueOrderByIdAsc();
    }
}
