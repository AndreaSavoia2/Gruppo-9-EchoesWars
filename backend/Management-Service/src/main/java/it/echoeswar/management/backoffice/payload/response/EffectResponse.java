package it.echoeswar.management.backoffice.payload.response;

import io.swagger.v3.oas.annotations.media.Schema;
import it.echoeswar.management.catalog.entity.Effect;
import it.echoeswar.management.catalog.enumerated.EffectCode;
import it.echoeswar.management.common.utils.FormatterString;
import lombok.Builder;

/** Public backoffice representation of an effect. */
@Builder
@Schema(name = "EffectResponse", description = "Public backoffice representation of an effect.")
public record EffectResponse(
        @Schema(description = "Unique effect identifier.", example = "1", format = "int32",
                accessMode = Schema.AccessMode.READ_ONLY, requiredMode = Schema.RequiredMode.REQUIRED)
        int id,

        @Schema(description = "Unique effect code.", example = "ASSAULT",
                accessMode = Schema.AccessMode.READ_ONLY, requiredMode = Schema.RequiredMode.REQUIRED)
        EffectCode code,

        @Schema(description = "Effect name in Italian.",
                accessMode = Schema.AccessMode.READ_ONLY, requiredMode = Schema.RequiredMode.REQUIRED)
        String nameIt,

        @Schema(description = "Effect name in English.",
                accessMode = Schema.AccessMode.READ_ONLY, requiredMode = Schema.RequiredMode.REQUIRED)
        String nameEn,

        @Schema(description = "Effect description in Italian, when available.", nullable = true,
                accessMode = Schema.AccessMode.READ_ONLY)
        String descriptionIt,

        @Schema(description = "Effect description in English, when available.", nullable = true,
                accessMode = Schema.AccessMode.READ_ONLY)
        String descriptionEn
) {
    public static EffectResponse from(Effect effect) {
        return EffectResponse.builder()
                .id(effect.getId())
                .code(effect.getCode())
                .nameIt(FormatterString.capitalizeFirstLetter(effect.getNameIt()))
                .nameEn(FormatterString.capitalizeFirstLetter(effect.getNameEn()))
                .descriptionIt(FormatterString.capitalizeFirstLetter(effect.getDescriptionIt()))
                .descriptionEn(FormatterString.capitalizeFirstLetter(effect.getDescriptionEn()))
                .build();
    }
}
