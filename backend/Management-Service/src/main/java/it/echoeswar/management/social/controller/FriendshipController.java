package it.echoeswar.management.social.controller;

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
import it.echoeswar.management.security.userdetails.CustomUserDetails;
import it.echoeswar.management.social.payload.response.FriendshipRequestResponse;
import it.echoeswar.management.social.service.FriendshipService;
import it.echoeswar.management.user.payload.response.UserSearchResponse;
import jakarta.validation.constraints.NotBlank;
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
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Exposes friendship-request operations available to authenticated users.
 */
@RequiredArgsConstructor
@RestController
@RequestMapping("/api")
@Tag(
        name = "Friendships",
        description = "Operations for sending and managing friendship requests."
)
public class FriendshipController {

    private final FriendshipService friendshipService;

    /**
     * Sends a friendship request from the authenticated user to the specified recipient.
     *
     * @param customUserDetails authenticated requester details
     * @param recipientUsername username of the request recipient
     * @return a created friendship-request response
     */
    @Operation(
            summary = "Send a friendship request",
            description = "Creates a request for the specified user. The requester is derived exclusively "
                    + "from the authenticated user's token, and the request starts in the PENDING status."
    )
    @SecurityRequirement(name = "bearerAuth")
    @ApiResponses({
            @ApiResponse(
                    responseCode = "201",
                    description = "Friendship request created successfully",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = ResponseApi.class)
                    )
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Invalid username or a request sent to the same user",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = ResponseApi.class)
                    )
            ),
            @ApiResponse(
                    responseCode = "401",
                    description = "Bearer token is missing, invalid, expired, or revoked",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = ResponseApi.class)
                    )
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "Recipient user does not exist or is no longer active",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = ResponseApi.class)
                    )
            ),
            @ApiResponse(
                    responseCode = "409",
                    description = "A pending request or accepted friendship already exists for this pair of users",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = ResponseApi.class)
                    )
            ),
            @ApiResponse(
                    responseCode = "403",
                    description = "Only users can send friendship requests",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = ResponseApi.class)
                    )
            )
    })
    @PreAuthorize("hasRole('USER')")
    @PostMapping("/v1/private/friendships/requests/{recipientUsername}")
    public ResponseEntity<?> sendFriendRequest(
            @Parameter(hidden = true)
            @AuthenticationPrincipal CustomUserDetails customUserDetails,
            @Parameter(
                    in = ParameterIn.PATH,
                    description = "Username of the user who will receive the request.",
                    example = "username",
                    required = true
            )
            @PathVariable @NotNull @NotBlank String recipientUsername
    ) {
        // The authenticated JWT principal is the only source of the requester identity.
        FriendshipRequestResponse friendshipRequest = friendshipService.sendFriendRequest(
                customUserDetails,
                recipientUsername
        );

        return ResponseApi.buildResponse(
                HttpStatus.CREATED,
                friendshipRequest,
                "Friendship request sent successfully."
        );
    }

    /**
     * Returns the pending friendship requests addressed to the authenticated user.
     *
     * @param customUserDetails authenticated recipient details
     * @return the pending received requests, possibly empty
     */
    @Operation(
            summary = "List received friendship requests",
            description = "Returns the pending friendship requests sent to the authenticated user, ordered "
                    + "from most recent to oldest."
    )
    @SecurityRequirement(name = "bearerAuth")
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Received friendship requests returned successfully",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = ResponseApi.class)
                    )
            ),
            @ApiResponse(
                    responseCode = "401",
                    description = "Bearer token is missing, invalid, expired, or revoked",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = ResponseApi.class)
                    )
            ),
            @ApiResponse(
                    responseCode = "403",
                    description = "Only users can view their received friendship requests",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = ResponseApi.class)
                    )
            )
    })
    @PreAuthorize("hasRole('USER')")
    @GetMapping("/v1/private/friendships/requests/received")
    public ResponseEntity<?> getReceivedFriendshipRequests(
            @Parameter(hidden = true)
            @AuthenticationPrincipal CustomUserDetails customUserDetails
    ) {
        List<FriendshipRequestResponse> friendshipRequests = friendshipService
                .getReceivedFriendshipRequests(customUserDetails);

        return friendshipRequests.isEmpty()
                ? ResponseApi.buildResponse(
                        HttpStatus.OK,
                        friendshipRequests,
                        "No received friendship requests found."
                )
                : ResponseApi.buildResponse(HttpStatus.OK, friendshipRequests);
    }

    /**
     * Returns the authenticated user's accepted friends.
     *
     * @param customUserDetails authenticated friendship participant
     * @return the user's friends, possibly empty
     */
    @Operation(
            summary = "List friends",
            description = "Returns the users with whom the authenticated user has an accepted friendship, "
                    + "ordered from most recently accepted to oldest."
    )
    @SecurityRequirement(name = "bearerAuth")
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Friends returned successfully",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = ResponseApi.class)
                    )
            ),
            @ApiResponse(
                    responseCode = "401",
                    description = "Bearer token is missing, invalid, expired, or revoked",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = ResponseApi.class)
                    )
            ),
            @ApiResponse(
                    responseCode = "403",
                    description = "Only users can view their friends",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = ResponseApi.class)
                    )
            )
    })
    @PreAuthorize("hasRole('USER')")
    @GetMapping("/v1/private/friendships")
    public ResponseEntity<?> getFriends(
            @Parameter(hidden = true)
            @AuthenticationPrincipal CustomUserDetails customUserDetails
    ) {
        List<UserSearchResponse> friends = friendshipService.getFriends(customUserDetails);

        return friends.isEmpty()
                ? ResponseApi.buildResponse(HttpStatus.OK, friends, "No friends found.")
                : ResponseApi.buildResponse(HttpStatus.OK, friends);
    }

    /**
     * Accepts a pending friendship request as its authenticated recipient.
     *
     * @param customUserDetails authenticated recipient details
     * @param friendshipId friendship-request identifier
     * @return the accepted friendship-request response
     */
    @Operation(
            summary = "Accept a friendship request",
            description = "Accepts a pending friendship request. Only the authenticated recipient can accept it."
    )
    @SecurityRequirement(name = "bearerAuth")
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Friendship request accepted successfully",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = ResponseApi.class)
                    )
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Invalid friendship request identifier",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = ResponseApi.class)
                    )
            ),
            @ApiResponse(
                    responseCode = "401",
                    description = "Bearer token is missing, invalid, expired, or revoked",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = ResponseApi.class)
                    )
            ),
            @ApiResponse(
                    responseCode = "403",
                    description = "Only the request recipient can accept it",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = ResponseApi.class)
                    )
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "Friendship request not found",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = ResponseApi.class)
                    )
            ),
            @ApiResponse(
                    responseCode = "409",
                    description = "Friendship request is no longer pending",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = ResponseApi.class)
                    )
            )
    })
    @PreAuthorize("hasRole('USER')")
    @PostMapping("/v1/private/friendships/requests/{friendshipId}/accept")
    public ResponseEntity<?> acceptFriendRequest(
            @Parameter(hidden = true)
            @AuthenticationPrincipal CustomUserDetails customUserDetails,
            @Parameter(
                    in = ParameterIn.PATH,
                    description = "Identifier of the friendship request to accept.",
                    example = "12",
                    required = true
            )
            @PathVariable @NotNull @Positive Long friendshipId
    ) {
        FriendshipRequestResponse friendshipRequest = friendshipService.acceptFriendRequest(
                customUserDetails,
                friendshipId
        );
        return ResponseApi.buildResponse(
                HttpStatus.OK,
                friendshipRequest,
                "Friendship request accepted successfully."
        );
    }

    /**
     * Rejects a pending friendship request as its authenticated recipient.
     *
     * @param customUserDetails authenticated recipient details
     * @param friendshipId friendship-request identifier
     * @return the rejected friendship-request response
     */
    @Operation(
            summary = "Reject a friendship request",
            description = "Rejects a pending friendship request. Only the authenticated recipient can reject it."
    )
    @SecurityRequirement(name = "bearerAuth")
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Friendship request rejected successfully",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = ResponseApi.class)
                    )
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Invalid friendship request identifier",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = ResponseApi.class)
                    )
            ),
            @ApiResponse(
                    responseCode = "401",
                    description = "Bearer token is missing, invalid, expired, or revoked",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = ResponseApi.class)
                    )
            ),
            @ApiResponse(
                    responseCode = "403",
                    description = "Only the request recipient can reject it",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = ResponseApi.class)
                    )
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "Friendship request not found",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = ResponseApi.class)
                    )
            ),
            @ApiResponse(
                    responseCode = "409",
                    description = "Friendship request is no longer pending",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = ResponseApi.class)
                    )
            )
    })
    @PreAuthorize("hasRole('USER')")
    @PostMapping("/v1/private/friendships/requests/{friendshipId}/reject")
    public ResponseEntity<?> rejectFriendRequest(
            @Parameter(hidden = true)
            @AuthenticationPrincipal CustomUserDetails customUserDetails,
            @Parameter(
                    in = ParameterIn.PATH,
                    description = "Identifier of the friendship request to reject.",
                    example = "12",
                    required = true
            )
            @PathVariable @NotNull @Positive Long friendshipId
    ) {
        FriendshipRequestResponse friendshipRequest = friendshipService.rejectFriendRequest(
                customUserDetails,
                friendshipId
        );
        return ResponseApi.buildResponse(
                HttpStatus.OK,
                friendshipRequest,
                "Friendship request rejected successfully."
        );
    }

    /**
     * Cancels a pending friendship request sent by the authenticated user.
     *
     * @param customUserDetails authenticated requester details
     * @param friendshipId friendship-request identifier
     * @return the cancelled friendship-request response
     */
    @Operation(
            summary = "Cancel a sent friendship request",
            description = "Cancels a pending friendship request. Only the authenticated requester can cancel it."
    )
    @SecurityRequirement(name = "bearerAuth")
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Friendship request cancelled successfully",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = ResponseApi.class)
                    )
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Invalid friendship request identifier",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = ResponseApi.class)
                    )
            ),
            @ApiResponse(
                    responseCode = "401",
                    description = "Bearer token is missing, invalid, expired, or revoked",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = ResponseApi.class)
                    )
            ),
            @ApiResponse(
                    responseCode = "403",
                    description = "Only the request sender can cancel it",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = ResponseApi.class)
                    )
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "Friendship request not found",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = ResponseApi.class)
                    )
            ),
            @ApiResponse(
                    responseCode = "409",
                    description = "Friendship request is no longer pending",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = ResponseApi.class)
                    )
            )
    })
    @PreAuthorize("hasRole('USER')")
    @PostMapping("/v1/private/friendships/requests/{friendshipId}/cancel")
    public ResponseEntity<?> cancelSentFriendRequest(
            @Parameter(hidden = true)
            @AuthenticationPrincipal CustomUserDetails customUserDetails,
            @Parameter(
                    in = ParameterIn.PATH,
                    description = "Identifier of the friendship request to cancel.",
                    example = "12",
                    required = true
            )
            @PathVariable @NotNull @Positive Long friendshipId
    ) {
        FriendshipRequestResponse friendshipRequest = friendshipService.cancelSentFriendRequest(
                customUserDetails,
                friendshipId
        );
        return ResponseApi.buildResponse(
                HttpStatus.OK,
                friendshipRequest,
                "Friendship request cancelled successfully."
        );
    }

    /**
     * Removes an accepted friendship for the authenticated participant.
     *
     * @param customUserDetails authenticated friendship participant
     * @param friendshipId identifier of the friendship to remove
     * @return the logically removed friendship
     */
    @Operation(
            summary = "Remove an accepted friendship",
            description = "Removes an accepted friendship for either participant. The operation is refused while "
                    + "a card-trade proposal is pending between the two users."
    )
    @SecurityRequirement(name = "bearerAuth")
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Friendship removed successfully",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = ResponseApi.class)
                    )
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Invalid friendship identifier",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = ResponseApi.class)
                    )
            ),
            @ApiResponse(
                    responseCode = "401",
                    description = "Bearer token is missing, invalid, expired, or revoked",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = ResponseApi.class)
                    )
            ),
            @ApiResponse(
                    responseCode = "403",
                    description = "Only a friendship participant can remove it",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = ResponseApi.class)
                    )
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "Friendship not found",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = ResponseApi.class)
                    )
            ),
            @ApiResponse(
                    responseCode = "409",
                    description = "Friendship is not accepted or has a pending trade proposal",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = ResponseApi.class)
                    )
            )
    })
    @PreAuthorize("hasRole('USER')")
    @DeleteMapping("/v1/private/friendships/{friendshipId}")
    public ResponseEntity<?> removeFriendship(
            @Parameter(hidden = true)
            @AuthenticationPrincipal CustomUserDetails customUserDetails,
            @Parameter(
                    in = ParameterIn.PATH,
                    description = "Identifier of the accepted friendship to remove.",
                    example = "12",
                    required = true
            )
            @PathVariable @NotNull @Positive Long friendshipId
    ) {
        FriendshipRequestResponse friendship = friendshipService.removeFriendship(
                customUserDetails,
                friendshipId
        );
        return ResponseApi.buildResponse(
                HttpStatus.OK,
                friendship,
                "Friendship removed successfully."
        );
    }
}
