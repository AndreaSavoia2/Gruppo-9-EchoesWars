package it.echoeswar.management.game.payload.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.util.UUID;

/** Data required to invite a friend to a match. */
@Schema(
        name = "CreateChallengeRequest",
        description = "The friend and READY deck selected by the authenticated challenger."
)
public record CreateChallengeRequest(

        @Schema(
                description = "Identifier of the accepted friend to invite.",
                format = "uuid",
                requiredMode = Schema.RequiredMode.REQUIRED
        )
        @NotNull(message = "The friend identifier is required.")
        UUID challengedUserId,

        @Schema(
                description = "Identifier of the READY deck owned by the authenticated challenger.",
                example = "42",
                requiredMode = Schema.RequiredMode.REQUIRED
        )
        @NotNull(message = "The deck identifier is required.")
        @Positive(message = "The deck identifier must be positive.")
        Long deckId
) {
}
