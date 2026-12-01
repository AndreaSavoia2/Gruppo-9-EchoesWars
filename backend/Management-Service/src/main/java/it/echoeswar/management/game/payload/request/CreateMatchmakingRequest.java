package it.echoeswar.management.game.payload.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

/**
 * Data required to add the authenticated player to the matchmaking queue.
 */
@Schema(
        name = "CreateMatchmakingRequest",
        description = "READY deck owned by the authenticated user to use when searching for an opponent."
)
public record CreateMatchmakingRequest(

        @Schema(
                description = "Identifier of the READY deck owned by the authenticated user.",
                example = "42",
                requiredMode = Schema.RequiredMode.REQUIRED
        )
        @NotNull(message = "The deck identifier is required.")
        @Positive(message = "The deck identifier must be positive.")
        Long deckId
) {
}
