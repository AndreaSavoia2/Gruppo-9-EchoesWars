package it.echoeswar.management.game.controller;

import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import it.echoeswar.management.common.api.ResponseApi;
import it.echoeswar.management.game.payload.request.CreateMatchmakingRequest;
import it.echoeswar.management.game.payload.response.MatchResponse;
import it.echoeswar.management.game.payload.response.MatchmakingRequestResponse;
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

/**
 * Exposes HTTP polling for the automatic queue and generated matches.
 */
@RequiredArgsConstructor
@RestController
@RequestMapping("/api/v1")
public class MatchmakingController {

    private final MatchmakingService matchmakingService;

    /**
     * Adds the authenticated player to the queue using one of their READY decks.
     */
    @PreAuthorize("hasRole('USER')")
    @SecurityRequirement(name = "bearerAuth")
    @PostMapping("/matchmaking/requests")
    public ResponseEntity<ResponseApi<MatchmakingRequestResponse>> createSearch(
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
    @PreAuthorize("hasRole('USER')")
    @SecurityRequirement(name = "bearerAuth")
    @GetMapping("/matchmaking/requests/current")
    public ResponseEntity<ResponseApi<MatchmakingRequestResponse>> getCurrentSearch(
            @AuthenticationPrincipal CustomUserDetails customUserDetails
    ) {
        MatchmakingRequestResponse search = matchmakingService.getCurrentSearch(customUserDetails.getId());
        return ResponseApi.buildResponse(HttpStatus.OK, search);
    }

    /**
     * Returns a request owned by the authenticated player.
     */
    @PreAuthorize("hasRole('USER')")
    @SecurityRequirement(name = "bearerAuth")
    @GetMapping("/matchmaking/requests/{requestId}")
    public ResponseEntity<ResponseApi<MatchmakingRequestResponse>> getSearch(
            @AuthenticationPrincipal CustomUserDetails customUserDetails,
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
    @PreAuthorize("hasRole('USER')")
    @SecurityRequirement(name = "bearerAuth")
    @DeleteMapping("/matchmaking/requests/{requestId}")
    public ResponseEntity<ResponseApi<MatchmakingRequestResponse>> cancelSearch(
            @AuthenticationPrincipal CustomUserDetails customUserDetails,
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
    @PreAuthorize("hasRole('USER')")
    @SecurityRequirement(name = "bearerAuth")
    @GetMapping("/matches/{matchId}")
    public ResponseEntity<ResponseApi<MatchResponse>> getMatch(
            @AuthenticationPrincipal CustomUserDetails customUserDetails,
            @PathVariable @Positive Long matchId
    ) {
        MatchResponse match = matchmakingService.getMatch(customUserDetails.getId(), matchId);
        return ResponseApi.buildResponse(HttpStatus.OK, match);
    }
}
