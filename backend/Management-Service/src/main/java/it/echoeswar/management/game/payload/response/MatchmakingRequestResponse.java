package it.echoeswar.management.game.payload.response;

import io.swagger.v3.oas.annotations.media.Schema;
import it.echoeswar.management.game.enumerated.MatchmakingRequestStatus;

import java.time.LocalDateTime;

/**
 * Public status of an authenticated user's matchmaking request.
 *
 * <p>The MMR is intentionally excluded from the response.</p>
 */
@Schema(
        name = "MatchmakingRequestResponse",
        description = "Opponent search and its persisted status."
)
public record MatchmakingRequestResponse(

        @Schema(description = "Request identifier.", example = "15")
        long id,

        @Schema(description = "Identifier of the deck locked by the request.", example = "42")
        long deckId,

        @Schema(description = "Search status.", example = "SEARCHING")
        MatchmakingRequestStatus status,

        @Schema(description = "Match created after matching; absent while the search is in progress.", example = "101")
        Long matchId,

        @Schema(description = "Time at which the player entered the queue.", format = "date-time")
        LocalDateTime createdAt,

        @Schema(description = "Time after which the search expires.", format = "date-time")
        LocalDateTime expiresAt
) {
}
