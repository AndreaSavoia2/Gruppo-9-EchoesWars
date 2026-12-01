package it.echoeswar.management.game.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import it.echoeswar.management.common.api.ResponseApi;
import it.echoeswar.management.game.payload.request.CreateMatchmakingRequest;
import it.echoeswar.management.game.payload.response.MatchResponse;
import it.echoeswar.management.game.payload.response.MatchmakingRequestResponse;
import it.echoeswar.management.game.payload.response.MatchSummaryResponse;
import it.echoeswar.management.game.service.MatchmakingService;
import it.echoeswar.management.security.userdetails.CustomUserDetails;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Exposes HTTP polling for the automatic queue and generated matches.
 *
 * <p>Clients create a search, poll its status until a match identifier is available, then use
 * the history and detail endpoints. Every read is scoped to the authenticated player; match
 * detail additionally includes the replay and the names of both selected decks.</p>
 */
@RequiredArgsConstructor
@RestController
@RequestMapping("/api/v1")
@Tag(
        name = "Matchmaking and matches",
        description = "Automatic matchmaking, match polling, match history, and match details."
)
public class MatchmakingController {

    private final MatchmakingService matchmakingService;

    /**
     * Adds the authenticated player to the queue using one of their READY decks.
     */
    @Operation(
            summary = "Start an automatic matchmaking search",
            description = "Adds the authenticated player to the matchmaking queue using one of their READY decks."
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "201",
                    description = "Matchmaking search created successfully",
                    content = @Content(schema = @Schema(implementation = ResponseApi.class))
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "The request body or deck identifier is invalid",
                    content = @Content(schema = @Schema(implementation = ResponseApi.class))
            ),
            @ApiResponse(
                    responseCode = "401",
                    description = "The bearer token is missing or invalid",
                    content = @Content(schema = @Schema(implementation = ResponseApi.class))
            ),
            @ApiResponse(
                    responseCode = "403",
                    description = "The account cannot use matchmaking",
                    content = @Content(schema = @Schema(implementation = ResponseApi.class))
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "The selected deck was not found",
                    content = @Content(schema = @Schema(implementation = ResponseApi.class))
            ),
            @ApiResponse(
                    responseCode = "409",
                    description = "The player already has a search or an active match",
                    content = @Content(schema = @Schema(implementation = ResponseApi.class))
            )
    })
    @PreAuthorize("hasRole('USER')")
    @SecurityRequirement(name = "bearerAuth")
    @PostMapping("/matchmaking/requests")
    public ResponseEntity<ResponseApi<MatchmakingRequestResponse>> createSearch(
            @Parameter(hidden = true)
            @AuthenticationPrincipal CustomUserDetails customUserDetails,
            @Valid @NotNull @RequestBody CreateMatchmakingRequest request
    ) {
        MatchmakingRequestResponse search = matchmakingService.createSearch(
                customUserDetails.getId(),
                request.deckId()
        );

        return ResponseApi.buildResponse(
                HttpStatus.CREATED,
                search,
                "Matchmaking search created successfully."
        );
    }

    /**
     * Returns the latest search that is still relevant to the authenticated player.
     */
    @Operation(
            summary = "Get the current matchmaking search",
            description = "Returns the authenticated player's latest SEARCHING or MATCHED request."
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Current matchmaking search returned successfully",
                    content = @Content(schema = @Schema(implementation = ResponseApi.class))
            ),
            @ApiResponse(
                    responseCode = "401",
                    description = "The bearer token is missing or invalid",
                    content = @Content(schema = @Schema(implementation = ResponseApi.class))
            ),
            @ApiResponse(
                    responseCode = "403",
                    description = "The account does not have the USER role",
                    content = @Content(schema = @Schema(implementation = ResponseApi.class))
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "The player has no current matchmaking search",
                    content = @Content(schema = @Schema(implementation = ResponseApi.class))
            )
    })
    @PreAuthorize("hasRole('USER')")
    @SecurityRequirement(name = "bearerAuth")
    @GetMapping("/matchmaking/requests/current")
    public ResponseEntity<ResponseApi<MatchmakingRequestResponse>> getCurrentSearch(
            @Parameter(hidden = true)
            @AuthenticationPrincipal CustomUserDetails customUserDetails
    ) {
        MatchmakingRequestResponse search = matchmakingService.getCurrentSearch(customUserDetails.getId());
        return ResponseApi.buildResponse(HttpStatus.OK, search);
    }

    /**
     * Returns a request owned by the authenticated player.
     */
    @Operation(
            summary = "Get a matchmaking search",
            description = "Returns a search only when it belongs to the authenticated player."
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Matchmaking search returned successfully",
                    content = @Content(schema = @Schema(implementation = ResponseApi.class))
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "The search identifier is invalid",
                    content = @Content(schema = @Schema(implementation = ResponseApi.class))
            ),
            @ApiResponse(
                    responseCode = "401",
                    description = "The bearer token is missing or invalid",
                    content = @Content(schema = @Schema(implementation = ResponseApi.class))
            ),
            @ApiResponse(
                    responseCode = "403",
                    description = "The search belongs to another player",
                    content = @Content(schema = @Schema(implementation = ResponseApi.class))
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "Matchmaking search not found",
                    content = @Content(schema = @Schema(implementation = ResponseApi.class))
            )
    })
    @PreAuthorize("hasRole('USER')")
    @SecurityRequirement(name = "bearerAuth")
    @GetMapping("/matchmaking/requests/{requestId}")
    public ResponseEntity<ResponseApi<MatchmakingRequestResponse>> getSearch(
            @Parameter(hidden = true)
            @AuthenticationPrincipal CustomUserDetails customUserDetails,
            @Parameter(
                    in = ParameterIn.PATH,
                    description = "Identifier of the matchmaking search.",
                    example = "15",
                    required = true
            )
            @PathVariable @Positive Long requestId
    ) {
        MatchmakingRequestResponse search = matchmakingService.getSearch(
                customUserDetails.getId(),
                requestId
        );
        return ResponseApi.buildResponse(HttpStatus.OK, search);
    }

    /**
     * Cancels an unmatched search and returns its final status.
     */
    @Operation(
            summary = "Cancel a matchmaking search",
            description = "Cancels a SEARCHING request before the scheduler matches it."
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Matchmaking search cancelled successfully",
                    content = @Content(schema = @Schema(implementation = ResponseApi.class))
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "The search identifier is invalid",
                    content = @Content(schema = @Schema(implementation = ResponseApi.class))
            ),
            @ApiResponse(
                    responseCode = "401",
                    description = "The bearer token is missing or invalid",
                    content = @Content(schema = @Schema(implementation = ResponseApi.class))
            ),
            @ApiResponse(
                    responseCode = "403",
                    description = "The search belongs to another player",
                    content = @Content(schema = @Schema(implementation = ResponseApi.class))
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "Matchmaking search not found",
                    content = @Content(schema = @Schema(implementation = ResponseApi.class))
            ),
            @ApiResponse(
                    responseCode = "409",
                    description = "The search is no longer cancellable",
                    content = @Content(schema = @Schema(implementation = ResponseApi.class))
            )
    })
    @PreAuthorize("hasRole('USER')")
    @SecurityRequirement(name = "bearerAuth")
    @DeleteMapping("/matchmaking/requests/{requestId}")
    public ResponseEntity<ResponseApi<MatchmakingRequestResponse>> cancelSearch(
            @Parameter(hidden = true)
            @AuthenticationPrincipal CustomUserDetails customUserDetails,
            @Parameter(
                    in = ParameterIn.PATH,
                    description = "Identifier of the matchmaking search.",
                    example = "15",
                    required = true
            )
            @PathVariable @Positive Long requestId
    ) {
        MatchmakingRequestResponse search = matchmakingService.cancelSearch(
                customUserDetails.getId(),
                requestId
        );
        return ResponseApi.buildResponse(
                HttpStatus.OK,
                search,
                "Matchmaking search canceled successfully."
        );
    }

    /**
     * Returns a match only when the authenticated user is one of its participants.
     */
    @Operation(
            summary = "Get a match detail",
            description = "Returns the match only to a participant. The cardDefinitions list contains one "
                    + "complete CardResponse per card code; replay card instances and events refer to those codes "
                    + "without repeating static card data."
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Match detail returned successfully",
                    content = @Content(schema = @Schema(implementation = ResponseApi.class))
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "The match identifier is invalid",
                    content = @Content(schema = @Schema(implementation = ResponseApi.class))
            ),
            @ApiResponse(
                    responseCode = "401",
                    description = "The bearer token is missing or invalid",
                    content = @Content(schema = @Schema(implementation = ResponseApi.class))
            ),
            @ApiResponse(
                    responseCode = "403",
                    description = "The match belongs to another player",
                    content = @Content(schema = @Schema(implementation = ResponseApi.class))
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "Match not found",
                    content = @Content(schema = @Schema(implementation = ResponseApi.class))
            )
    })
    @PreAuthorize("hasRole('USER')")
    @SecurityRequirement(name = "bearerAuth")
    @GetMapping("/matches/{matchId}")
    public ResponseEntity<ResponseApi<MatchResponse>> getMatch(
            @Parameter(hidden = true)
            @AuthenticationPrincipal CustomUserDetails customUserDetails,
            @Parameter(
                    in = ParameterIn.PATH,
                    description = "Identifier of the match.",
                    example = "101",
                    required = true
            )
            @PathVariable @Positive Long matchId
    ) {
        MatchResponse match = matchmakingService.getMatch(customUserDetails.getId(), matchId);
        return ResponseApi.buildResponse(HttpStatus.OK, match);
    }

    /**
     * Returns the completed match history of the authenticated player.
     */
    @Operation(
            summary = "List completed matches",
            description = "Returns completed matches involving the authenticated player, ordered from newest to oldest."
    )
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Completed match history returned successfully",
                    content = @Content(schema = @Schema(implementation = ResponseApi.class))
            ),
            @ApiResponse(
                    responseCode = "401",
                    description = "The bearer token is missing or invalid",
                    content = @Content(schema = @Schema(implementation = ResponseApi.class))
            ),
            @ApiResponse(
                    responseCode = "403",
                    description = "The account does not have the USER role",
                    content = @Content(schema = @Schema(implementation = ResponseApi.class))
            )
    })
    @PreAuthorize("hasRole('USER')")
    @SecurityRequirement(name = "bearerAuth")
    @GetMapping({"/matches", "/matches/completed"})
    public ResponseEntity<ResponseApi<List<MatchSummaryResponse>>> getCompletedMatches(
            @Parameter(hidden = true)
            @AuthenticationPrincipal CustomUserDetails customUserDetails
    ) {
        List<MatchSummaryResponse> matches = matchmakingService.getCompletedMatches(
                customUserDetails.getId()
        );
        return ResponseApi.buildResponse(HttpStatus.OK, matches);
    }
}
