package it.echoeswar.management.catalog.payload.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import it.echoeswar.management.catalog.entity.Card;
import it.echoeswar.management.catalog.entity.Effect;
import it.echoeswar.management.catalog.entity.Faction;
import it.echoeswar.management.catalog.entity.School;
import it.echoeswar.management.catalog.entity.Tier;
import it.echoeswar.management.collection.entity.UserCard;
import it.echoeswar.management.common.utils.FormatterString;
import lombok.Builder;

/**
 * Response payload representing a card together with its related faction,
 * school and tier information.
 *
 * <p>Text fields are returned with the first letter capitalized
 * (see {@link FormatterString#capitalizeFirstLetter(String)}).</p>
 *
 * @param id             unique identifier of the card
 * @param code           unique code of the card
 * @param nameIt         card name in Italian
 * @param nameEn         card name in English
 * @param descriptionIt  card description in Italian
 * @param descriptionEn  card description in English
 * @param attack         attack value of the card
 * @param defense        defense value of the card
 * @param cost           cost required to play the card
 * @param illustrationUrl URL of the card illustration
 * @param frameMaskUrl    URL of the mask overlay associated with the card tier
 * @param frameUrl        URL of the frame associated with the card tier
 * @param echoesId       identifier of the faction the card belongs to
 * @param echoesCode     faction code
 * @param echoesColor    faction color in hexadecimal notation
 * @param echoesIconDeskUrl URL of the faction icon for desktop layouts
 * @param echoesIconMobileUrl URL of the faction icon for mobile layouts
 * @param echoesNameIt   faction name in Italian
 * @param echoesNameEn   faction name in English
 * @param schoolId       identifier of the school the card belongs to
 * @param schoolCode     school code
 * @param schoolIconDeskUrl URL of the school icon for desktop layouts
 * @param schoolIconMobileUrl URL of the school icon for mobile layouts
 * @param schoolNameIt   school name in Italian
 * @param schoolNameEn   school name in English
 * @param tierLevel      level of the tier associated with the card
 * @param tierCode       tier code
 * @param tierNameIt     tier name in Italian
 * @param tierNameEn     tier name in English
 * @param effectCode     effect code, when the card has an effect
 * @param effectNameIt        effect name in Italian, when the card has an effect
 * @param effectNameEn        effect name in English, when the card has an effect
 * @param effectDescriptionIt effect description in Italian, when the card has an effect
 * @param effectDescriptionEn effect description in English, when the card has an effect
 */
@Builder(toBuilder = true)
@Schema(
        name = "CardResponse",
        description = "Public catalog representation of a card with flattened faction, school, and tier data."
)
public record CardResponse(
        @Schema(
                description = "Unique card identifier.",
                example = "101",
                format = "int64",
                accessMode = Schema.AccessMode.READ_ONLY,
                requiredMode = Schema.RequiredMode.REQUIRED
        )
        long id,

        @Schema(
                description = "Unique catalog code of the card.",
                example = "DOM01",
                accessMode = Schema.AccessMode.READ_ONLY,
                requiredMode = Schema.RequiredMode.REQUIRED
        )
        String code,

        @Schema(
                description = "Card name in Italian.",
                example = "Guardiano",
                accessMode = Schema.AccessMode.READ_ONLY,
                requiredMode = Schema.RequiredMode.REQUIRED
        )
        String nameIt,

        @Schema(
                description = "Card name in English.",
                example = "Guardian",
                accessMode = Schema.AccessMode.READ_ONLY,
                requiredMode = Schema.RequiredMode.REQUIRED
        )
        String nameEn,

        @Schema(
                description = "Card description in Italian, when available.",
                example = "Protegge gli alleati.",
                nullable = true,
                accessMode = Schema.AccessMode.READ_ONLY
        )
        String descriptionIt,

        @Schema(
                description = "Card description in English, when available.",
                example = "Protects allies.",
                nullable = true,
                accessMode = Schema.AccessMode.READ_ONLY
        )
        String descriptionEn,

        @Schema(
                description = "Attack value of the card.",
                example = "4",
                format = "int32",
                minimum = "0",
                maximum = "127",
                accessMode = Schema.AccessMode.READ_ONLY,
                requiredMode = Schema.RequiredMode.REQUIRED
        )
        byte attack,

        @Schema(
                description = "Defense value of the card.",
                example = "6",
                format = "int32",
                minimum = "0",
                maximum = "127",
                accessMode = Schema.AccessMode.READ_ONLY,
                requiredMode = Schema.RequiredMode.REQUIRED
        )
        byte defense,

        @Schema(
                description = "Cost required to play the card.",
                example = "3",
                format = "int32",
                minimum = "1",
                maximum = "10",
                accessMode = Schema.AccessMode.READ_ONLY,
                requiredMode = Schema.RequiredMode.REQUIRED
        )
        byte cost,

        @Schema(
                description = "URL of the card illustration, when available.",
                example = "https://cdn.echoeswar.it/cards/dominion-001.png",
                format = "uri",
                nullable = true,
                accessMode = Schema.AccessMode.READ_ONLY
        )
        String illustrationUrl,

        @Schema(
                description = "URL of the mask overlay associated with the card tier, when available.",
                example = "https://cdn.echoeswar.it/tiers/common-mask.png",
                format = "uri",
                nullable = true,
                accessMode = Schema.AccessMode.READ_ONLY
        )
        String frameMaskUrl,

        @Schema(
                description = "URL of the frame associated with the card tier, when available.",
                example = "https://cdn.echoeswar.it/tiers/common-frame.png",
                format = "uri",
                nullable = true,
                accessMode = Schema.AccessMode.READ_ONLY
        )
        String frameUrl,

        @Schema(
                description = "Identifier of the faction to which the card belongs.",
                example = "1",
                format = "int32",
                minimum = "1",
                maximum = "127",
                accessMode = Schema.AccessMode.READ_ONLY,
                requiredMode = Schema.RequiredMode.REQUIRED
        )
        byte echoesId,

        @Schema(
                description = "Faction code.",
                example = "DOMINION",
                accessMode = Schema.AccessMode.READ_ONLY,
                requiredMode = Schema.RequiredMode.REQUIRED
        )
        String echoesCode,

        @Schema(
                description = "Faction color in hexadecimal notation.",
                example = "#8B0000",
                pattern = "^#[0-9A-Fa-f]{6}$",
                accessMode = Schema.AccessMode.READ_ONLY,
                requiredMode = Schema.RequiredMode.REQUIRED
        )
        String echoesColor,

        @Schema(
                description = "URL of the faction icon for desktop layouts, when available.",
                example = "https://cdn.echoeswar.it/factions/dominion-desktop.png",
                format = "uri",
                nullable = true,
                accessMode = Schema.AccessMode.READ_ONLY
        )
        String echoesIconDeskUrl,

        @Schema(
                description = "URL of the faction icon for mobile layouts, when available.",
                example = "https://cdn.echoeswar.it/factions/dominion-mobile.png",
                format = "uri",
                nullable = true,
                accessMode = Schema.AccessMode.READ_ONLY
        )
        String echoesIconMobileUrl,

        @Schema(
                description = "Faction name in Italian.",
                example = "Dominio",
                accessMode = Schema.AccessMode.READ_ONLY,
                requiredMode = Schema.RequiredMode.REQUIRED
        )
        String echoesNameIt,

        @Schema(
                description = "Faction name in English.",
                example = "Dominion",
                accessMode = Schema.AccessMode.READ_ONLY,
                requiredMode = Schema.RequiredMode.REQUIRED
        )
        String echoesNameEn,

        @Schema(
                description = "Identifier of the school to which the card belongs.",
                example = "1",
                format = "int32",
                minimum = "1",
                maximum = "127",
                accessMode = Schema.AccessMode.READ_ONLY,
                requiredMode = Schema.RequiredMode.REQUIRED
        )
        byte schoolId,

        @Schema(
                description = "School code.",
                example = "WARRIOR",
                accessMode = Schema.AccessMode.READ_ONLY,
                requiredMode = Schema.RequiredMode.REQUIRED
        )
        String schoolCode,

        @Schema(
                description = "URL of the school icon for desktop layouts, when available.",
                example = "https://cdn.echoeswar.it/schools/warrior-desktop.png",
                format = "uri",
                nullable = true,
                accessMode = Schema.AccessMode.READ_ONLY
        )
        String schoolIconDeskUrl,

        @Schema(
                description = "URL of the school icon for mobile layouts, when available.",
                example = "https://cdn.echoeswar.it/schools/warrior-mobile.png",
                format = "uri",
                nullable = true,
                accessMode = Schema.AccessMode.READ_ONLY
        )
        String schoolIconMobileUrl,

        @Schema(
                description = "School name in Italian.",
                example = "Guerriero",
                accessMode = Schema.AccessMode.READ_ONLY,
                requiredMode = Schema.RequiredMode.REQUIRED
        )
        String schoolNameIt,

        @Schema(
                description = "School name in English.",
                example = "Warrior",
                accessMode = Schema.AccessMode.READ_ONLY,
                requiredMode = Schema.RequiredMode.REQUIRED
        )
        String schoolNameEn,

        @Schema(
                description = "Numeric level of the card tier.",
                example = "1",
                format = "int32",
                minimum = "1",
                accessMode = Schema.AccessMode.READ_ONLY,
                requiredMode = Schema.RequiredMode.REQUIRED
        )
        int tierLevel,

        @Schema(
                description = "Tier code.",
                example = "COMMON",
                accessMode = Schema.AccessMode.READ_ONLY,
                requiredMode = Schema.RequiredMode.REQUIRED
        )
        String tierCode,

        @Schema(
                description = "Tier name in Italian.",
                example = "Comune",
                accessMode = Schema.AccessMode.READ_ONLY,
                requiredMode = Schema.RequiredMode.REQUIRED
        )
        String tierNameIt,

        @Schema(
                description = "Tier name in English.",
                example = "Common",
                accessMode = Schema.AccessMode.READ_ONLY,
                requiredMode = Schema.RequiredMode.REQUIRED
        )
        String tierNameEn,

        @Schema(
                description = "Effect code, when the card has an effect.",
                example = "PROTECTIVE_SHIELD",
                nullable = true,
                accessMode = Schema.AccessMode.READ_ONLY
        )
        String effectCode,

        @Schema(
                description = "Effect name in Italian, when the card has an effect.",
                example = "Scudo protettivo",
                nullable = true,
                accessMode = Schema.AccessMode.READ_ONLY
        )
        String effectNameIt,

        @Schema(
                description = "Effect name in English, when the card has an effect.",
                example = "Protective shield",
                nullable = true,
                accessMode = Schema.AccessMode.READ_ONLY
        )
        String effectNameEn,

        @Schema(
                description = "Effect description in Italian, when the card has an effect.",
                example = "Riduce di 2 il danno subito dagli alleati.",
                nullable = true,
                accessMode = Schema.AccessMode.READ_ONLY
        )
        String effectDescriptionIt,

        @Schema(
                description = "Effect description in English, when the card has an effect.",
                example = "Reduces damage taken by allies by 2.",
                nullable = true,
                accessMode = Schema.AccessMode.READ_ONLY
        )
        String effectDescriptionEn,

        @JsonInclude(JsonInclude.Include.NON_NULL)
        @Schema(
                description = "Number of copies of this card in the context represented by the response, "
                        + "such as a user's collection or a deck.",
                example = "2",
                format = "int32",
                minimum = "1",
                accessMode = Schema.AccessMode.READ_ONLY,
                requiredMode = Schema.RequiredMode.REQUIRED
        )
        Integer quantity
) {
    /**
     * Builds a {@link CardResponse} from a {@link Card} entity, flattening the
     * related faction, school and tier data into a single object.
     *
     * @param card the card entity to convert; its faction, school and tier
     *             must not be {@code null}
     * @return a new {@code CardResponse} populated from the given entity
     */
    public static CardResponse from(Card card) {
        return from(card, null);
    }

    /**
     * Builds a card response for a card in an authenticated user's collection.
     *
     * @param userCard collection entry containing the card and its owned quantity
     * @return flattened card response with the owned quantity
     */
    public static CardResponse from(UserCard userCard) {
        return from(userCard.getCard(), userCard.getQuantity());
    }

    /**
     * Builds a {@link CardResponse} from a card and an optional contextual quantity.
     *
     * <p>The quantity may represent owned copies in a collection or copies assigned to a deck,
     * depending on the endpoint that creates the response.</p>
     *
     * @param card catalog card to convert; its faction, school and tier must not be {@code null}
     * @param quantity number of copies represented by the response, or {@code null} when not applicable
     * @return a flattened response populated from the given card
     */
    public static CardResponse from(Card card, Integer quantity) {
        Faction faction = card.getFaction();
        School school = card.getSchool();
        Tier tier = card.getTier();
        Effect effect = card.getEffect();

        return CardResponse.builder()
                .id(card.getId())
                .code(FormatterString.capitalizeFirstLetter(card.getCode()))
                .nameIt(FormatterString.capitalizeFirstLetter(card.getNameIt()))
                .nameEn(FormatterString.capitalizeFirstLetter(card.getNameEn()))
                .descriptionIt(FormatterString.capitalizeFirstLetter(card.getDescriptionIt()))
                .descriptionEn(FormatterString.capitalizeFirstLetter(card.getDescriptionEn()))
                .attack(card.getAttack())
                .defense(card.getDefense())
                .cost(card.getPlayCost())
                .illustrationUrl(card.getImageUrl())
                .frameMaskUrl(tier.getMaskUrl())
                .frameUrl(tier.getFrameUrl())
                .echoesId(faction.getId())
                .echoesCode(faction.getCode() == null ? null : faction.getCode().name())
                .echoesColor(faction.getColorHex())
                .echoesIconDeskUrl(faction.getIconDeskUrl())
                .echoesIconMobileUrl(faction.getIconMobileUrl())
                .echoesNameIt(FormatterString.capitalizeFirstLetter(faction.getNameIt()))
                .echoesNameEn(FormatterString.capitalizeFirstLetter(faction.getNameEn()))
                .schoolId(school.getId())
                .schoolCode(school.getCode() == null ? null : school.getCode().name())
                .schoolIconDeskUrl(school.getIconDeskUrl())
                .schoolIconMobileUrl(school.getIconMobileUrl())
                .schoolNameIt(FormatterString.capitalizeFirstLetter(school.getNameIt()))
                .schoolNameEn(FormatterString.capitalizeFirstLetter(school.getNameEn()))
                .tierLevel(tier.getLevel())
                .tierCode(tier.getCode() == null ? null : tier.getCode().name())
                .tierNameIt(FormatterString.capitalizeFirstLetter(tier.getNameIt()))
                .tierNameEn(FormatterString.capitalizeFirstLetter(tier.getNameEn()))
                .effectCode(effect == null || effect.getCode() == null ? null : effect.getCode().name())
                .effectNameIt(effect == null ? null : FormatterString.capitalizeFirstLetter(effect.getNameIt()))
                .effectNameEn(effect == null ? null : FormatterString.capitalizeFirstLetter(effect.getNameEn()))
                .effectDescriptionIt(effect == null ? null : FormatterString.capitalizeFirstLetter(effect.getDescriptionIt()))
                .effectDescriptionEn(effect == null ? null : FormatterString.capitalizeFirstLetter(effect.getDescriptionEn()))
                .quantity(quantity)
                .build();
    }
}
