package it.echoeswar.management.backoffice.service;

import it.echoeswar.management.backoffice.payload.response.EffectResponse;
import it.echoeswar.management.catalog.entity.Card;
import it.echoeswar.management.catalog.entity.Effect;
import it.echoeswar.management.catalog.entity.Faction;
import it.echoeswar.management.catalog.entity.School;
import it.echoeswar.management.catalog.entity.Tier;
import it.echoeswar.management.catalog.enumerated.EffectCode;
import it.echoeswar.management.catalog.payload.response.CardResponse;
import it.echoeswar.management.catalog.repository.CardRepository;
import it.echoeswar.management.catalog.repository.EffectRepository;
import it.echoeswar.management.catalog.repository.FactionRepository;
import it.echoeswar.management.catalog.repository.SchoolRepository;
import it.echoeswar.management.catalog.repository.TierRepository;
import it.echoeswar.management.common.exception.ResourceNotFoundException;
import it.echoeswar.management.pack.repository.GamePackageRepository;
import it.echoeswar.management.pack.repository.PackagePullRuleRepository;
import it.echoeswar.management.pack.repository.PackageVersionRepository;
import it.echoeswar.management.pack.utils.ValidatePackUtils;
import it.echoeswar.management.storage.CardImageStorageService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BackofficeServiceTest {

    private static final long CARD_ID = 42L;
    private static final String IMAGE_URL = "https://cdn.example.test/images/cards/dom01.png";

    @Mock
    private CardRepository cardRepository;
    @Mock
    private EffectRepository effectRepository;
    @Mock
    private FactionRepository factionRepository;
    @Mock
    private SchoolRepository schoolRepository;
    @Mock
    private TierRepository tierRepository;
    @Mock
    private GamePackageRepository gamePackageRepository;
    @Mock
    private ValidatePackUtils validatePackUtils;
    @Mock
    private PackagePullRuleRepository packagePullRuleRepository;
    @Mock
    private PackageVersionRepository packageVersionRepository;
    @Mock
    private CardImageStorageService cardImageStorageService;
    @Mock
    private MultipartFile image;

    private BackofficeService backofficeService;

    @BeforeEach
    void setUp() {
        backofficeService = new BackofficeService(
                cardRepository,
                effectRepository,
                factionRepository,
                schoolRepository,
                tierRepository,
                gamePackageRepository,
                validatePackUtils,
                packagePullRuleRepository,
                packageVersionRepository,
                cardImageStorageService
        );
    }

    @Test
    void getAllEffectsReturnsMappedEffects() {
        Effect effect = Effect.builder()
                .id(7)
                .code(EffectCode.ASSAULT)
                .nameIt("assalto")
                .nameEn("assault")
                .descriptionIt("aumenta l'attacco")
                .descriptionEn("increases attack")
                .active(false)
                .build();
        when(effectRepository.findAll()).thenReturn(List.of(effect));

        List<EffectResponse> effects = backofficeService.getAllEffects();

        assertEquals(List.of(new EffectResponse(
                7, EffectCode.ASSAULT, "Assalto", "Assault",
                "Aumenta l'attacco", "Increases attack"
        )), effects);
    }

    @Test
    void uploadCardImageAssignsUploadedUrlToExistingCard() {
        Card card = card();
        when(cardRepository.findById(CARD_ID)).thenReturn(Optional.of(card));
        when(cardImageStorageService.upload(eq("DOM01"), eq(image))).thenReturn(IMAGE_URL);
        when(cardRepository.save(card)).thenReturn(card);

        CardResponse response = backofficeService.uploadCardImage(CARD_ID, image);

        assertEquals(IMAGE_URL, card.getImageUrl());
        assertEquals(CARD_ID, response.id());
        verify(cardRepository).save(card);
    }

    @Test
    void uploadCardImageRejectsUnknownCardBeforeUploadingFile() {
        when(cardRepository.findById(CARD_ID)).thenReturn(Optional.empty());

        assertThrows(
                ResourceNotFoundException.class,
                () -> backofficeService.uploadCardImage(CARD_ID, image)
        );

        verifyNoInteractions(cardImageStorageService);
        verify(cardRepository, never()).save(any());
    }

    private Card card() {
        Faction faction = Faction.builder()
                .id((byte) 1)
                .nameIt("dominio")
                .nameEn("dominion")
                .build();
        School school = School.builder()
                .id((byte) 2)
                .nameIt("mago")
                .nameEn("mage")
                .build();
        Tier tier = Tier.builder()
                .id((byte) 3)
                .nameIt("comune")
                .nameEn("common")
                .level(1)
                .build();

        return Card.builder()
                .id(CARD_ID)
                .code("DOM01")
                .nameIt("guardiano")
                .nameEn("guardian")
                .attack((byte) 4)
                .defense((byte) 6)
                .playCost((byte) 3)
                .faction(faction)
                .school(school)
                .tier(tier)
                .build();
    }
}
