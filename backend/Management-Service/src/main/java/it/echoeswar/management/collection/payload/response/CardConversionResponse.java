package it.echoeswar.management.collection.payload.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;

/**
 * Outcome of converting one fixed batch of duplicate card copies into credits.
 */
@Schema(
        name = "CardConversionResponse",
        description = "Result of converting ten identical duplicate cards into credits."
)
@Builder
public record CardConversionResponse(

        @Schema(description = "Identifier of the converted card.", example = "42")
        long cardId,

        @Schema(description = "Number of card copies destroyed by this conversion.", example = "10")
        int convertedQuantity,

        @Schema(description = "Credits granted for the converted batch.", example = "10")
        long creditsEarned,

        @Schema(description = "Copies of this card remaining in the collection after conversion.", example = "4")
        int remainingQuantity,

        @Schema(description = "Credit-wallet balance after the conversion.", example = "125")
        long creditBalance
) {
}
