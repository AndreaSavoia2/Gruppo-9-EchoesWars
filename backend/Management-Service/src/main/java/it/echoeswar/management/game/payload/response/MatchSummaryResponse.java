package it.echoeswar.management.game.payload.response;

import io.swagger.v3.oas.annotations.media.Schema;
import it.echoeswar.management.game.enumerated.MatchResult;
import it.echoeswar.management.game.enumerated.MatchOutcome;

import java.time.LocalDateTime;

/** Compact representation of a completed match for the authenticated player's history. */
@Schema(
        name = "MatchSummaryResponse",
        description = "The main information shown in the completed-match history."
)
public record MatchSummaryResponse(

        @Schema(description = "Match identifier.", example = "101")
        long id,

        @Schema(description = "Time at which the match ended.", format = "date-time")
        LocalDateTime endedAt,

        @Schema(description = "Persisted match result.", example = "PLAYER_ONE_WIN")
        MatchResult result,

        @Schema(description = "Result from the authenticated player's perspective.", example = "WIN")
        MatchOutcome outcome,

        @Schema(description = "Name of the deck used by the authenticated player.", example = "Flames and Shadows")
        String deckName
) {
}
