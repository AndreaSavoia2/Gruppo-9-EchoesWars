package it.echoeswar.management.social.payload.response;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;

/**
 * Explains whether the authenticated user may currently create a card-trade proposal.
 */
@Schema(
        name = "TradingEligibilityResponse",
        description = "Trading-unlock, cooldown, and active-proposal state for the authenticated user."
)
public record TradingEligibilityResponse(

        @Schema(description = "Whether the completed-valid-match requirement has been met.", example = "true")
        boolean tradingUnlocked,

        @Schema(description = "Number of valid completed matches currently recorded.", example = "13")
        long completedValidMatches,

        @Schema(description = "Number of valid completed matches required to unlock trading.", example = "10")
        int requiredValidMatches,

        @Schema(description = "Whether a previously completed trade still prevents another one.", example = "false")
        boolean cooldownActive,

        @Schema(description = "Earliest instant at which the cooldown permits trading; absent if no cooldown applies.", format = "date-time")
        Instant nextEligibleAt,

        @Schema(description = "Whether the user currently has a pending outgoing proposal.", example = "false")
        boolean hasActiveOutgoingProposal,

        @Schema(description = "Whether the user can currently create a proposal, before recipient/card-specific checks.", example = "true")
        boolean canCreateProposal
) {
}
