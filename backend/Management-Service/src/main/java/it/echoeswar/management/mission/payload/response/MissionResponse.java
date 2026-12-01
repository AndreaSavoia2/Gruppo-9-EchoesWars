package it.echoeswar.management.mission.payload.response;

import io.swagger.v3.oas.annotations.media.Schema;
import it.echoeswar.management.mission.entity.Mission;
import it.echoeswar.management.mission.entity.UserMission;

import java.time.Instant;

/** Public catalog entry together with the authenticated user's current progress. */
@Schema(name = "MissionResponse", description = "Mission definition and personal progress.")
public record MissionResponse(
        long id,
        String code,
        String nameIt,
        String nameEn,
        String descriptionIt,
        String descriptionEn,
        long rewardCredits,
        long progress,
        long targetProgress,
        long secondaryProgress,
        long secondaryTargetProgress,
        boolean completed,
        Instant completedAt
) {

    public static MissionResponse from(Mission mission, UserMission userMission) {
        long progress = userMission == null ? 0L : userMission.getProgress();
        long secondaryProgress = userMission == null ? 0L : userMission.getSecondaryProgress();
        Instant completedAt = userMission == null ? null : userMission.getCompletedAt();

        return new MissionResponse(
                mission.getId(),
                mission.getCode(),
                mission.getNameIt(),
                mission.getNameEn(),
                mission.getDescriptionIt(),
                mission.getDescriptionEn(),
                mission.getRewardCredits(),
                progress,
                mission.getTargetProgress(),
                secondaryProgress,
                mission.getSecondaryTargetProgress(),
                completedAt != null,
                completedAt
        );
    }
}
