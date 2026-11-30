package it.echoeswar.management.social.payload.response;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Snapshot of whether the recipient can currently provide the card requested by a trade.
 */
@Schema(
        name = "RequestedCardAvailabilityResponse",
        description = "Current availability of the card requested from the trade recipient."
)
public record RequestedCardAvailabilityResponse(

        @Schema(
                description = "Whether the recipient owns at least one copy that is not reserved for another trade.",
                example = "true"
        )
        boolean available
) {
}
