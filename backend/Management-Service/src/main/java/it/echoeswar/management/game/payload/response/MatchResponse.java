package it.echoeswar.management.game.payload.response;

import io.swagger.v3.oas.annotations.media.Schema;
import it.echoeswar.management.catalog.payload.response.CardResponse;
import it.echoeswar.management.game.enumerated.MatchResult;
import it.echoeswar.management.game.enumerated.MatchStatus;
import tools.jackson.databind.JsonNode;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

/**
 * Public result of a match accessible to one of its participants.
 * Card definitions are listed once; card instances and replay events refer to their codes.
 */
@Schema(
        name = "MatchResponse",
        description = "Status, result, deduplicated card definitions, and replay of a match."
)
public record MatchResponse(

        @Schema(description = "Match identifier.", example = "101")
        long id,

        @Schema(description = "Identifier of the challenge that created this match.", example = "88")
        long challengeId,

        @Schema(description = "Match lifecycle status.", example = "COMPLETED")
        MatchStatus status,

        @Schema(description = "Match result, available only after completion.", example = "PLAYER_ONE_WIN")
        MatchResult result,

        @Schema(description = "Winner identifier; absent for a draw or an unfinished match.")
        UUID winnerUserId,

        @Schema(description = "First player's final life.", example = "12")
        Integer playerOneFinalLife,

        @Schema(description = "Second player's final life.", example = "0")
        Integer playerTwoFinalLife,

        @Schema(description = "Total number of rounds played.", example = "18")
        Integer totalRounds,

        @Schema(description = "Engine version that produced the result.", example = "1.0.0")
        String engineVersion,

        @Schema(description = "Reason provided when match execution fails.")
        String failureReason,

        @Schema(description = "Replay state and events. Card instances reference cardDefinitions by cardCode; "
                + "static card attributes are omitted from the state to avoid repetition.")
        JsonNode replay,

        @Schema(description = "Time at which execution started.", format = "date-time")
        LocalDateTime startedAt,

        @Schema(description = "Time at which execution ended.", format = "date-time")
        LocalDateTime endedAt,

        @Schema(description = "Match creation time.", format = "date-time")
        LocalDateTime createdAt,

        @Schema(description = "Name of the challenger's deck.", example = "Flames and Shadows")
        String challengerDeckName,

        @Schema(description = "Name of the challenged player's deck.", example = "Wind Guardians")
        String challengedDeckName,

        @Schema(description = "One complete CardResponse per card code used by the replay. "
                + "Combat values come from the match snapshot; names, artwork, and icons come "
                + "from the current catalog. Empty before a replay exists.",
                accessMode = Schema.AccessMode.READ_ONLY)
        List<CardResponse> cardDefinitions
) {

    /** Preserves callers that construct a match detail before replay card definitions are loaded. */
    public MatchResponse(
            long id,
            long challengeId,
            MatchStatus status,
            MatchResult result,
            UUID winnerUserId,
            Integer playerOneFinalLife,
            Integer playerTwoFinalLife,
            Integer totalRounds,
            String engineVersion,
            String failureReason,
            JsonNode replay,
            LocalDateTime startedAt,
            LocalDateTime endedAt,
            LocalDateTime createdAt,
            String challengerDeckName,
            String challengedDeckName
    ) {
        this(id, challengeId, status, result, winnerUserId, playerOneFinalLife,
                playerTwoFinalLife, totalRounds, engineVersion, failureReason, replay,
                startedAt, endedAt, createdAt, challengerDeckName, challengedDeckName, List.of());
    }

    /**
     * Preserves the previous constructor used by callers that do not load deck details.
     */
    public MatchResponse(
            long id,
            long challengeId,
            MatchStatus status,
            MatchResult result,
            UUID winnerUserId,
            Integer playerOneFinalLife,
            Integer playerTwoFinalLife,
            Integer totalRounds,
            String engineVersion,
            String failureReason,
            JsonNode replay,
            LocalDateTime startedAt,
            LocalDateTime endedAt,
            LocalDateTime createdAt
    ) {
        this(
                id,
                challengeId,
                status,
                result,
                winnerUserId,
                playerOneFinalLife,
                playerTwoFinalLife,
                totalRounds,
                engineVersion,
                failureReason,
                replay,
                startedAt,
                endedAt,
                createdAt,
                null,
                null,
                List.of()
        );
    }
}
