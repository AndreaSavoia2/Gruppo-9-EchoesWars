package it.echoeswar.management.game.payload.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

/** Data required for the invited player to accept a challenge. */
@Schema(
        name = "AcceptChallengeRequest",
        description = "READY deck selected by the invited player when accepting a challenge."
)
public record AcceptChallengeRequest(

        @Schema(
                description = "Identifier of the READY deck owned by the authenticated recipient.",
                example = "57",
                requiredMode = Schema.RequiredMode.REQUIRED
        )
        @NotNull(message = "The deck identifier is required.")
        @Positive(message = "The deck identifier must be positive.")
        Long deckId
) {
}
