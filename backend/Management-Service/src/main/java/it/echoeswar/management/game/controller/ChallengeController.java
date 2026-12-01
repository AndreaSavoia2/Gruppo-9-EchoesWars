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
import it.echoeswar.management.game.payload.request.AcceptChallengeRequest;
import it.echoeswar.management.game.payload.request.CreateChallengeRequest;
import it.echoeswar.management.game.payload.response.ChallengeResponse;
import it.echoeswar.management.game.service.ChallengeService;
import it.echoeswar.management.security.userdetails.CustomUserDetails;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * HTTP endpoints for challenges sent directly to friends.
 *
 * <p>The challenger chooses a friend and a ready deck. The invited player can inspect the
 * pending invitation, accept it with a second ready deck, and thereby trigger the same snapshot
 * and asynchronous match execution flow used by automatic matchmaking.</p>
 */
@RequiredArgsConstructor
@RestController
@RequestMapping("/api/v1/challenges")
@Tag(
        name = "Friend challenges",
        description = "Invite a friend to a match and accept the invitation with a selected deck."
)
public class ChallengeController {

    private final ChallengeService challengeService;

    /** Creates the pending invitation after validating friendship and the challenger's deck. */
    @Operation(
            summary = "Send a challenge to a friend",
            description = "Creates a pending challenge using a READY deck owned by the authenticated player."
    )
    @SecurityRequirement(name = "bearerAuth")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Challenge sent successfully", content = @Content(schema = @Schema(implementation = ResponseApi.class))),
            @ApiResponse(responseCode = "400", description = "The request body or identifier is invalid", content = @Content(schema = @Schema(implementation = ResponseApi.class))),
            @ApiResponse(responseCode = "401", description = "The bearer token is missing or invalid", content = @Content(schema = @Schema(implementation = ResponseApi.class))),
            @ApiResponse(responseCode = "403", description = "The account or deck cannot be used", content = @Content(schema = @Schema(implementation = ResponseApi.class))),
            @ApiResponse(responseCode = "404", description = "The selected friend or deck was not found", content = @Content(schema = @Schema(implementation = ResponseApi.class))),
            @ApiResponse(responseCode = "409", description = "The target is not a friend or a challenge/match conflicts", content = @Content(schema = @Schema(implementation = ResponseApi.class)))
    })
    @PreAuthorize("hasRole('USER')")
    @PostMapping
    public ResponseEntity<ResponseApi<ChallengeResponse>> sendChallenge(
            @Parameter(hidden = true)
            @AuthenticationPrincipal CustomUserDetails customUserDetails,
            @Valid @NotNull @RequestBody CreateChallengeRequest request
    ) {
        ChallengeResponse challenge = challengeService.sendChallenge(
                customUserDetails.getId(),
                request
        );
        return ResponseApi.buildResponse(
                HttpStatus.CREATED,
                challenge,
                "Challenge sent successfully."
        );
    }

    /** Returns pending invitations addressed to the authenticated player. */
    @Operation(
            summary = "List received challenges",
            description = "Returns pending challenges addressed to the authenticated player."
    )
    @SecurityRequirement(name = "bearerAuth")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Received challenges returned successfully", content = @Content(schema = @Schema(implementation = ResponseApi.class))),
            @ApiResponse(responseCode = "401", description = "The bearer token is missing or invalid", content = @Content(schema = @Schema(implementation = ResponseApi.class))),
            @ApiResponse(responseCode = "403", description = "The account does not have the USER role", content = @Content(schema = @Schema(implementation = ResponseApi.class)))
    })
    @PreAuthorize("hasRole('USER')")
    @GetMapping("/received")
    public ResponseEntity<ResponseApi<List<ChallengeResponse>>> getReceivedChallenges(
            @Parameter(hidden = true)
            @AuthenticationPrincipal CustomUserDetails customUserDetails
    ) {
        return ResponseApi.buildResponse(
                HttpStatus.OK,
                challengeService.getReceivedChallenges(customUserDetails.getId())
        );
    }

    /** Returns pending invitations created by the authenticated player. */
    @Operation(
            summary = "List sent challenges",
            description = "Returns pending challenges sent by the authenticated player."
    )
    @SecurityRequirement(name = "bearerAuth")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Sent challenges returned successfully", content = @Content(schema = @Schema(implementation = ResponseApi.class))),
            @ApiResponse(responseCode = "401", description = "The bearer token is missing or invalid", content = @Content(schema = @Schema(implementation = ResponseApi.class))),
            @ApiResponse(responseCode = "403", description = "The account does not have the USER role", content = @Content(schema = @Schema(implementation = ResponseApi.class)))
    })
    @PreAuthorize("hasRole('USER')")
    @GetMapping("/sent")
    public ResponseEntity<ResponseApi<List<ChallengeResponse>>> getSentChallenges(
            @Parameter(hidden = true)
            @AuthenticationPrincipal CustomUserDetails customUserDetails
    ) {
        return ResponseApi.buildResponse(
                HttpStatus.OK,
                challengeService.getSentChallenges(customUserDetails.getId())
        );
    }

    /** Returns challenge details only to one of the two participating players. */
    @Operation(
            summary = "Read a challenge",
            description = "Returns a challenge only when the authenticated player participates in it."
    )
    @SecurityRequirement(name = "bearerAuth")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Challenge returned successfully", content = @Content(schema = @Schema(implementation = ResponseApi.class))),
            @ApiResponse(responseCode = "400", description = "The challenge identifier is invalid", content = @Content(schema = @Schema(implementation = ResponseApi.class))),
            @ApiResponse(responseCode = "401", description = "The bearer token is missing or invalid", content = @Content(schema = @Schema(implementation = ResponseApi.class))),
            @ApiResponse(responseCode = "403", description = "The challenge belongs to another player", content = @Content(schema = @Schema(implementation = ResponseApi.class))),
            @ApiResponse(responseCode = "404", description = "Challenge not found", content = @Content(schema = @Schema(implementation = ResponseApi.class)))
    })
    @PreAuthorize("hasRole('USER')")
    @GetMapping("/{challengeId}")
    public ResponseEntity<ResponseApi<ChallengeResponse>> getChallenge(
            @Parameter(hidden = true)
            @AuthenticationPrincipal CustomUserDetails customUserDetails,
            @Parameter(
                    in = ParameterIn.PATH,
                    description = "Identifier of the challenge.",
                    example = "88",
                    required = true
            )
            @PathVariable @NotNull @Positive Long challengeId
    ) {
        return ResponseApi.buildResponse(
                HttpStatus.OK,
                challengeService.getChallenge(customUserDetails.getId(), challengeId)
        );
    }

    /** Accepts a pending invitation and queues the generated match for asynchronous execution. */
    @Operation(
            summary = "Accept a challenge",
            description = "The invited player chooses a READY deck; a match is created and executed asynchronously."
    )
    @SecurityRequirement(name = "bearerAuth")
    @ApiResponses({
            @ApiResponse(responseCode = "202", description = "Challenge accepted and match creation queued", content = @Content(schema = @Schema(implementation = ResponseApi.class))),
            @ApiResponse(responseCode = "400", description = "The request body or challenge identifier is invalid", content = @Content(schema = @Schema(implementation = ResponseApi.class))),
            @ApiResponse(responseCode = "401", description = "The bearer token is missing or invalid", content = @Content(schema = @Schema(implementation = ResponseApi.class))),
            @ApiResponse(responseCode = "403", description = "Only the invited player can accept", content = @Content(schema = @Schema(implementation = ResponseApi.class))),
            @ApiResponse(responseCode = "404", description = "Challenge or selected deck not found", content = @Content(schema = @Schema(implementation = ResponseApi.class))),
            @ApiResponse(responseCode = "409", description = "The challenge, friendship, deck, or player state is invalid", content = @Content(schema = @Schema(implementation = ResponseApi.class)))
    })
    @PreAuthorize("hasRole('USER')")
    @PostMapping("/{challengeId}/accept")
    public ResponseEntity<ResponseApi<ChallengeResponse>> acceptChallenge(
            @Parameter(hidden = true)
            @AuthenticationPrincipal CustomUserDetails customUserDetails,
            @Parameter(
                    in = ParameterIn.PATH,
                    description = "Identifier of the pending challenge to accept.",
                    example = "88",
                    required = true
            )
            @PathVariable @NotNull @Positive Long challengeId,
            @Valid @NotNull @RequestBody AcceptChallengeRequest request
    ) {
        ChallengeResponse challenge = challengeService.acceptChallenge(
                customUserDetails.getId(),
                challengeId,
                request
        );
        return ResponseApi.buildResponse(
                HttpStatus.ACCEPTED,
                challenge,
                "Challenge accepted and match created successfully."
        );
    }

    /** Rejects a pending invitation as the invited player. */
    @Operation(
            summary = "Reject a challenge",
            description = "Rejects a pending challenge received by the authenticated player."
    )
    @SecurityRequirement(name = "bearerAuth")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Challenge rejected successfully", content = @Content(schema = @Schema(implementation = ResponseApi.class))),
            @ApiResponse(responseCode = "400", description = "The challenge identifier is invalid", content = @Content(schema = @Schema(implementation = ResponseApi.class))),
            @ApiResponse(responseCode = "401", description = "The bearer token is missing or invalid", content = @Content(schema = @Schema(implementation = ResponseApi.class))),
            @ApiResponse(responseCode = "403", description = "Only the invited player can reject the challenge", content = @Content(schema = @Schema(implementation = ResponseApi.class))),
            @ApiResponse(responseCode = "404", description = "Challenge not found", content = @Content(schema = @Schema(implementation = ResponseApi.class))),
            @ApiResponse(responseCode = "409", description = "The challenge is no longer pending", content = @Content(schema = @Schema(implementation = ResponseApi.class)))
    })
    @PreAuthorize("hasRole('USER')")
    @PostMapping("/{challengeId}/reject")
    public ResponseEntity<ResponseApi<ChallengeResponse>> rejectChallenge(
            @Parameter(hidden = true)
            @AuthenticationPrincipal CustomUserDetails customUserDetails,
            @Parameter(
                    in = ParameterIn.PATH,
                    description = "Identifier of the pending challenge to reject.",
                    example = "88",
                    required = true
            )
            @PathVariable @NotNull @Positive Long challengeId
    ) {
        return ResponseApi.buildResponse(
                HttpStatus.OK,
                challengeService.rejectChallenge(customUserDetails.getId(), challengeId),
                "Challenge rejected successfully."
        );
    }

    /** Cancels a pending invitation as the player who sent it. */
    @Operation(
            summary = "Cancel a sent challenge",
            description = "Cancels a pending challenge sent by the authenticated player."
    )
    @SecurityRequirement(name = "bearerAuth")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Challenge cancelled successfully", content = @Content(schema = @Schema(implementation = ResponseApi.class))),
            @ApiResponse(responseCode = "400", description = "The challenge identifier is invalid", content = @Content(schema = @Schema(implementation = ResponseApi.class))),
            @ApiResponse(responseCode = "401", description = "The bearer token is missing or invalid", content = @Content(schema = @Schema(implementation = ResponseApi.class))),
            @ApiResponse(responseCode = "403", description = "Only the challenger can cancel the challenge", content = @Content(schema = @Schema(implementation = ResponseApi.class))),
            @ApiResponse(responseCode = "404", description = "Challenge not found", content = @Content(schema = @Schema(implementation = ResponseApi.class))),
            @ApiResponse(responseCode = "409", description = "The challenge is no longer pending", content = @Content(schema = @Schema(implementation = ResponseApi.class)))
    })
    @PreAuthorize("hasRole('USER')")
    @PostMapping("/{challengeId}/cancel")
    public ResponseEntity<ResponseApi<ChallengeResponse>> cancelChallenge(
            @Parameter(hidden = true)
            @AuthenticationPrincipal CustomUserDetails customUserDetails,
            @Parameter(
                    in = ParameterIn.PATH,
                    description = "Identifier of the pending challenge to cancel.",
                    example = "88",
                    required = true
            )
            @PathVariable @NotNull @Positive Long challengeId
    ) {
        return ResponseApi.buildResponse(
                HttpStatus.OK,
                challengeService.cancelChallenge(customUserDetails.getId(), challengeId),
                "Challenge cancelled successfully."
        );
    }
}
