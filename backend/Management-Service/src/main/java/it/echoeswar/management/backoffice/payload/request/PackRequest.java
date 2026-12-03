package it.echoeswar.management.backoffice.payload.request;

import io.swagger.v3.oas.annotations.media.Schema;
import it.echoeswar.management.pack.entity.PackagePullRule;
import jakarta.validation.constraints.*;
import lombok.Builder;

/**
 * Request payload used by the back-office to create a new pack.
 *
 * <p>Code and names are mandatory, while descriptions are optional.
 * All fields are validated against the maximum lengths allowed by the
 * database schema.</p>
 * @param nameIt        pack name in Italian (required, max 100 characters)
 * @param nameEn        pack name in English (required, max 100 characters)
 * @param descriptionIt pack description in Italian, may be {@code null}
 *                      (max 250 characters)
 * @param descriptionEn pack description in English, may be {@code null}
 *                      (max 250 characters)
 */
@Builder
@Schema(
        name = "PackRequest",
        description = "Payload for creating a pack"
)
public record PackRequest(

        @Schema(description = "Pack name in Italian", example = "Pacchetto settimanale",
                requiredMode = Schema.RequiredMode.REQUIRED)
        @NotBlank
        @Size(max = 150)
        String nameIt,

        @Schema(description = "Pack name in English", example = "Weekly pack",
                requiredMode = Schema.RequiredMode.REQUIRED)
        @NotBlank
        @Size(max = 150)
        String nameEn,

        @Schema(description = "Pack description in Italian, when available",
                example = "Pacchetto disponibile ogni settimana", nullable = true)
        @Size(max = 5000) //limite massimo ragionevole per evitare payload enormi
        String descriptionIt,

        @Schema(description = "Pack description in English, when available",
                example = "Available pack every week", nullable = true)
        @Size(max = 5000)
        String descriptionEn,

        @Schema(description = "number pf cards for package",
                example = "5", nullable = true)
        @Positive
        int cardsPerPackage,

        @Schema(description = "garanted number of common cards",
                example = "5", nullable = true)
        @PositiveOrZero
        int guaranteCommonCards,

        @Schema(description = "garanted number of rare cards",
                example = "3", nullable = true)
        @PositiveOrZero
        int guaranteRareCards,

        @Schema(description = "number of cycle before have a legendary card in the package",
                example = "5", nullable = true)
        @Positive
        int cycleLength,

        @Schema(description = "percentage of random to have a common card",
                example = "5", nullable = true)
        @PositiveOrZero
        int  randomCommonThreshold,

        @Schema(description = "percentage of random to have a rare card",
                example = "5", nullable = true)
        @Positive
        int  randomRareThreshold,

        @Schema(description = "Pack price in credits",
                example = "250", nullable = true)
        @Min(0)
        @Max(10000)
        Long priceCredits

) {

}