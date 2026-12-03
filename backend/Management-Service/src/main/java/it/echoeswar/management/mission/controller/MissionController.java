package it.echoeswar.management.mission.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import it.echoeswar.management.common.api.ResponseApi;
import it.echoeswar.management.mission.payload.response.MissionResponse;
import it.echoeswar.management.mission.service.MissionService;
import it.echoeswar.management.security.userdetails.CustomUserDetails;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Exposes the fixed mission catalog and the authenticated user's progress. */
@RestController
@RequiredArgsConstructor
@RequestMapping("/api")
@Tag(name = "Missions", description = "Account-wide mission progress and rewards")
public class MissionController {

    private final MissionService missionService;

    @Operation(
            summary = "Retrieve missions and personal progress",
            description = "Returns the active mission catalog. Each mission can be completed only once "
                    + "per account and its reward is credited automatically when the requirement is met."
    )
    @SecurityRequirement(name = "bearerAuth")
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Missions retrieved successfully",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = ResponseApi.class)
                    )
            ),
            @ApiResponse(responseCode = "401", description = "Bearer token is missing or invalid"),
            @ApiResponse(responseCode = "403", description = "Only users can view their missions"),
            @ApiResponse(responseCode = "404", description = "Authenticated user no longer exists")
    })
    @PreAuthorize("hasRole('USER')")
    @GetMapping("/v1/private/missions")
    public ResponseEntity<?> getMissions(
            @Parameter(hidden = true)
            @AuthenticationPrincipal CustomUserDetails customUserDetails
    ) {
        List<MissionResponse> missions = missionService.getMissions(customUserDetails.getId());
        return missions.isEmpty()
                ? ResponseApi.buildResponse(HttpStatus.OK, missions, "No missions are configured.")
                : ResponseApi.buildResponse(HttpStatus.OK, missions);
    }
}
