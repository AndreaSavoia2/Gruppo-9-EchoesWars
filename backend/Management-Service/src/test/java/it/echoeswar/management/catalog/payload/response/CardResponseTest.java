package it.echoeswar.management.catalog.payload.response;

import it.echoeswar.management.catalog.entity.Card;
import it.echoeswar.management.catalog.entity.Faction;
import it.echoeswar.management.catalog.entity.School;
import it.echoeswar.management.catalog.entity.Tier;
import it.echoeswar.management.catalog.enumerated.EchoesCode;
import it.echoeswar.management.catalog.enumerated.SchoolCode;
import it.echoeswar.management.catalog.enumerated.TierCode;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class CardResponseTest {

    @Test
    void mapsCardArtworkFramesAndRelatedIcons() {
        Card card = Card.builder()
                .id(42L)
                .code("DOM01")
                .nameIt("guardiano")
                .nameEn("guardian")
                .descriptionIt("protezione")
                .descriptionEn("protection")
                .attack((byte) 2)
                .defense((byte) 4)
                .playCost((byte) 3)
                .imageUrl("https://example.test/cards/dom01.png")
                .faction(Faction.builder()
                        .id((byte) 1)
                        .code(EchoesCode.DOMINION)
                        .nameIt("dominio")
                        .nameEn("dominion")
                        .colorHex("#8B0000")
                        .iconDeskUrl("https://example.test/factions/dominion-desktop.png")
                        .iconMobileUrl("https://example.test/factions/dominion-mobile.png")
                        .build())
                .school(School.builder()
                        .id((byte) 2)
                        .code(SchoolCode.MAGE)
                        .nameIt("mago")
                        .nameEn("mage")
                        .iconDeskUrl("https://example.test/schools/mage-desktop.png")
                        .iconMobileUrl("https://example.test/schools/mage-mobile.png")
                        .build())
                .tier(Tier.builder()
                        .id((byte) 1)
                        .code(TierCode.COMMON)
                        .nameIt("comune")
                        .nameEn("common")
                        .level(1)
                        .maskUrl("https://example.test/tiers/common-mask.png")
                        .frameUrl("https://example.test/tiers/common-frame.png")
                        .build())
                .build();

        CardResponse response = CardResponse.from(card);

        assertEquals("https://example.test/cards/dom01.png", response.illustrationUrl());
        assertEquals("https://example.test/tiers/common-mask.png", response.frameMaskUrl());
        assertEquals("https://example.test/tiers/common-frame.png", response.frameUrl());
        assertEquals("DOMINION", response.echoesCode());
        assertEquals("#8B0000", response.echoesColor());
        assertEquals("https://example.test/factions/dominion-desktop.png", response.echoesIconDeskUrl());
        assertEquals("https://example.test/factions/dominion-mobile.png", response.echoesIconMobileUrl());
        assertEquals("MAGE", response.schoolCode());
        assertEquals("https://example.test/schools/mage-desktop.png", response.schoolIconDeskUrl());
        assertEquals("https://example.test/schools/mage-mobile.png", response.schoolIconMobileUrl());
        assertEquals("COMMON", response.tierCode());
        assertEquals("Comune", response.tierNameIt());
        assertEquals("Common", response.tierNameEn());
    }
}
