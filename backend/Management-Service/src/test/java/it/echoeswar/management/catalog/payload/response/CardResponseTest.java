package it.echoeswar.management.catalog.payload.response;

import it.echoeswar.management.catalog.entity.Card;
import it.echoeswar.management.catalog.entity.Faction;
import it.echoeswar.management.catalog.entity.School;
import it.echoeswar.management.catalog.entity.Tier;
import it.echoeswar.management.catalog.enumerated.SchoolCode;
import it.echoeswar.management.catalog.enumerated.TierCode;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class CardResponseTest {

    @Test
    void mapsImagesFromTheExistingTierAndSchoolRelations() {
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
                        .nameIt("dominio")
                        .nameEn("dominion")
                        .build())
                .school(School.builder()
                        .id((byte) 2)
                        .code(SchoolCode.MAGE)
                        .nameIt("mago")
                        .nameEn("mage")
                        .imageUrl("https://example.test/schools/mage.png")
                        .build())
                .tier(Tier.builder()
                        .id((byte) 1)
                        .code(TierCode.COMMON)
                        .nameIt("comune")
                        .nameEn("common")
                        .level(1)
                        .imageUrl("https://example.test/tiers/common.png")
                        .build())
                .build();

        CardResponse response = CardResponse.from(card);

        assertEquals("https://example.test/cards/dom01.png", response.artUrl());
        assertEquals("https://example.test/tiers/common.png", response.frameImageUrl());
        assertEquals("https://example.test/schools/mage.png", response.schoolImageUrl());
    }
}
