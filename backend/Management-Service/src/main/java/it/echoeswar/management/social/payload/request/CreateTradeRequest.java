package it.echoeswar.management.social.payload.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.util.UUID;

/**
 * Cards and recipient selected by the authenticated sender when proposing a trade.
 *
 * <p>The sender is deliberately absent: it is always derived from the authenticated principal.</p>
 */
@Schema(
        name = "CreateTradeRequest",
        description = "A one-for-one card-trade proposal addressed to a specific friend."
)
public record CreateTradeRequest(

        @Schema(
                description = "Identifier of the friend who may accept or reject the proposal.",
                format = "uuid",
                requiredMode = Schema.RequiredMode.REQUIRED
        )
        @NotNull(message = "The recipient identifier is required.")
        UUID recipientId,

        @Schema(
                description = "Identifier of the card offered from the authenticated sender's collection.",
                example = "1",
                requiredMode = Schema.RequiredMode.REQUIRED
        )
        @NotNull(message = "The offered card identifier is required.")
        @Positive(message = "The offered card identifier must be positive.")
        Long offeredCardId,

        @Schema(
                description = "Identifier of the equally rare card requested from the recipient.",
                example = "2",
                requiredMode = Schema.RequiredMode.REQUIRED
        )
        @NotNull(message = "The requested card identifier is required.")
        @Positive(message = "The requested card identifier must be positive.")
        Long requestedCardId
) {
}
