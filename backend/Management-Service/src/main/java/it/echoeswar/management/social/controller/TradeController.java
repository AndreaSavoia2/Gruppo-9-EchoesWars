package it.echoeswar.management.social.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import it.echoeswar.management.common.api.ResponseApi;
import it.echoeswar.management.security.userdetails.CustomUserDetails;
import it.echoeswar.management.social.enumerated.TradeStatus;
import it.echoeswar.management.social.payload.request.CreateTradeRequest;
import it.echoeswar.management.social.payload.response.RequestedCardAvailabilityResponse;
import it.echoeswar.management.social.payload.response.TradeResponse;
import it.echoeswar.management.social.payload.response.TradingEligibilityResponse;
import it.echoeswar.management.social.service.TradeService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * Exposes friend-to-friend card-trading operations for authenticated users.
 */
@RequiredArgsConstructor
@RestController
@RequestMapping("/api/v1/private/trades")
@Tag(
        name = "Trades",
        description = "One-for-one card trade proposals between established friends"
)
public class TradeController {

    private final TradeService tradeService;

    @Operation(
            summary = "Create a card-trade proposal",
            description = "Reserves one offered card for a designated friend. The sender is always the authenticated user."
    )
    @SecurityRequirement(name = "bearerAuth")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Trade proposal created", content = @Content(
                    mediaType = "application/json", schema = @Schema(implementation = ResponseApi.class))),
            @ApiResponse(responseCode = "400", description = "Invalid request", content = @Content(
                    mediaType = "application/json", schema = @Schema(implementation = ResponseApi.class))),
            @ApiResponse(responseCode = "403", description = "Only users can create trade proposals", content = @Content(
                    mediaType = "application/json", schema = @Schema(implementation = ResponseApi.class))),
            @ApiResponse(responseCode = "404", description = "Recipient or card not found", content = @Content(
                    mediaType = "application/json", schema = @Schema(implementation = ResponseApi.class))),
            @ApiResponse(responseCode = "409", description = "Trading rule or current state prevents the proposal", content = @Content(
                    mediaType = "application/json", schema = @Schema(implementation = ResponseApi.class)))
    })
    @PreAuthorize("hasRole('USER')")
    @PostMapping
    public ResponseEntity<?> createProposal(
            @Parameter(hidden = true)
            @AuthenticationPrincipal CustomUserDetails customUserDetails,
            @Valid @NotNull @RequestBody CreateTradeRequest request
    ) {
        TradeResponse trade = tradeService.createProposal(customUserDetails.getId(), request);
        return ResponseApi.buildResponse(
                HttpStatus.CREATED,
                trade,
                "Trade proposal created successfully."
        );
    }

    @Operation(
            summary = "Retrieve personal trade history",
            description = "Returns a zero-based page of trade proposals in which the authenticated user is a participant."
    )
    @SecurityRequirement(name = "bearerAuth")
    @PreAuthorize("hasRole('USER')")
    @GetMapping
    public ResponseEntity<?> getTradeHistory(
            @Parameter(hidden = true)
            @AuthenticationPrincipal CustomUserDetails customUserDetails,
            @Parameter(description = "Optional lifecycle-status filter.", example = "COMPLETED")
            @RequestParam(required = false) TradeStatus status,
            @Parameter(description = "Zero-based page number.", example = "0")
            @RequestParam(defaultValue = "0") @Min(0) int pageNumber,
            @Parameter(description = "Number of proposals per page.", example = "20")
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int pageSize
    ) {
        Map<String, Object> history = tradeService.getTrades(
                customUserDetails.getId(),
                status,
                pageNumber,
                pageSize
        );
        return ResponseApi.buildResponse(HttpStatus.OK, history);
    }

    @Operation(
            summary = "Retrieve a trade proposal",
            description = "Returns a proposal only when the authenticated user is its sender or designated recipient."
    )
    @SecurityRequirement(name = "bearerAuth")
    @PreAuthorize("hasRole('USER')")
    @GetMapping("/{tradeId}")
    public ResponseEntity<?> getTrade(
            @Parameter(hidden = true)
            @AuthenticationPrincipal CustomUserDetails customUserDetails,
            @PathVariable @Positive Long tradeId
    ) {
        TradeResponse trade = tradeService.getTrade(customUserDetails.getId(), tradeId);
        return ResponseApi.buildResponse(HttpStatus.OK, trade);
    }

    @Operation(
            summary = "Retrieve incoming pending proposals",
            description = "Returns the pending proposals addressed to the authenticated user."
    )
    @SecurityRequirement(name = "bearerAuth")
    @PreAuthorize("hasRole('USER')")
    @GetMapping("/incoming")
    public ResponseEntity<?> getIncomingProposals(
            @Parameter(hidden = true)
            @AuthenticationPrincipal CustomUserDetails customUserDetails
    ) {
        List<TradeResponse> proposals = tradeService.getIncomingProposals(customUserDetails.getId());
        return ResponseApi.buildResponse(HttpStatus.OK, proposals);
    }

    @Operation(
            summary = "Retrieve outgoing pending proposals",
            description = "Returns the pending proposals created by the authenticated user."
    )
    @SecurityRequirement(name = "bearerAuth")
    @PreAuthorize("hasRole('USER')")
    @GetMapping("/outgoing")
    public ResponseEntity<?> getOutgoingProposals(
            @Parameter(hidden = true)
            @AuthenticationPrincipal CustomUserDetails customUserDetails
    ) {
        List<TradeResponse> proposals = tradeService.getOutgoingProposals(customUserDetails.getId());
        return ResponseApi.buildResponse(HttpStatus.OK, proposals);
    }

    @Operation(
            summary = "Retrieve trading eligibility",
            description = "Shows the match unlock, cooldown, and active-outgoing-proposal conditions for the authenticated user."
    )
    @SecurityRequirement(name = "bearerAuth")
    @PreAuthorize("hasRole('USER')")
    @GetMapping("/eligibility")
    public ResponseEntity<?> getEligibility(
            @Parameter(hidden = true)
            @AuthenticationPrincipal CustomUserDetails customUserDetails
    ) {
        TradingEligibilityResponse eligibility = tradeService.getEligibility(customUserDetails.getId());
        return ResponseApi.buildResponse(HttpStatus.OK, eligibility);
    }

    @Operation(
            summary = "Check requested-card availability",
            description = "Checks whether the designated recipient currently owns an unreserved copy of the card requested by a pending proposal."
    )
    @SecurityRequirement(name = "bearerAuth")
    @PreAuthorize("hasRole('USER')")
    @GetMapping("/{tradeId}/requested-card-availability")
    public ResponseEntity<?> getRequestedCardAvailability(
            @Parameter(hidden = true)
            @AuthenticationPrincipal CustomUserDetails customUserDetails,
            @PathVariable @Positive Long tradeId
    ) {
        RequestedCardAvailabilityResponse availability = tradeService.getRequestedCardAvailability(
                customUserDetails.getId(),
                tradeId
        );
        return ResponseApi.buildResponse(HttpStatus.OK, availability);
    }

    @Operation(
            summary = "Accept a pending trade proposal",
            description = "The designated recipient atomically transfers both cards and starts both participants' cooldowns."
    )
    @SecurityRequirement(name = "bearerAuth")
    @PreAuthorize("hasRole('USER')")
    @PostMapping("/{tradeId}/accept")
    public ResponseEntity<?> acceptProposal(
            @Parameter(hidden = true)
            @AuthenticationPrincipal CustomUserDetails customUserDetails,
            @PathVariable @Positive Long tradeId
    ) {
        TradeResponse trade = tradeService.acceptProposal(customUserDetails.getId(), tradeId);
        return ResponseApi.buildResponse(HttpStatus.OK, trade, "Trade completed successfully.");
    }

    @Operation(
            summary = "Reject a pending trade proposal",
            description = "Only the designated recipient may reject a non-expired pending proposal."
    )
    @SecurityRequirement(name = "bearerAuth")
    @PreAuthorize("hasRole('USER')")
    @PostMapping("/{tradeId}/reject")
    public ResponseEntity<?> rejectProposal(
            @Parameter(hidden = true)
            @AuthenticationPrincipal CustomUserDetails customUserDetails,
            @PathVariable @Positive Long tradeId
    ) {
        TradeResponse trade = tradeService.rejectProposal(customUserDetails.getId(), tradeId);
        return ResponseApi.buildResponse(HttpStatus.OK, trade, "Trade proposal rejected successfully.");
    }

    @Operation(
            summary = "Cancel a pending trade proposal",
            description = "Only the sender may cancel a non-expired pending proposal."
    )
    @SecurityRequirement(name = "bearerAuth")
    @PreAuthorize("hasRole('USER')")
    @PostMapping("/{tradeId}/cancel")
    public ResponseEntity<?> cancelProposal(
            @Parameter(hidden = true)
            @AuthenticationPrincipal CustomUserDetails customUserDetails,
            @PathVariable @Positive Long tradeId
    ) {
        TradeResponse trade = tradeService.cancelProposal(customUserDetails.getId(), tradeId);
        return ResponseApi.buildResponse(HttpStatus.OK, trade, "Trade proposal cancelled successfully.");
    }
}
